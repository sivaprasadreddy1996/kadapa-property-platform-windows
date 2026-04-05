package com.kadapaproperty.search.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.query_dsl.*;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import com.kadapaproperty.search.dto.SearchFilterRequest;
import com.kadapaproperty.search.entity.PropertyDocument;
import com.kadapaproperty.search.repository.PropertySearchRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service @RequiredArgsConstructor @Slf4j
public class SearchService {

    private final ElasticsearchClient esClient;
    private final PropertySearchRepository searchRepository;

    /**
     * Full-featured property search:
     * text match + geo_distance + price range + type + mandal + verified filter
     * Featured listings rank higher. Sorted by score DESC then createdAt DESC.
     */
    public List<PropertyDocument> search(SearchFilterRequest req) {
        try {
            List<Query> mustQueries = new ArrayList<>();
            List<Query> filterQueries = new ArrayList<>();

            // Only active properties
            filterQueries.add(Query.of(q -> q.term(t -> t.field("status").value("ACTIVE"))));

            // Full-text search on title, description, area, landmark
            if (req.getQuery() != null && !req.getQuery().isBlank()) {
                mustQueries.add(Query.of(q -> q.multiMatch(m -> m
                    .fields("title^3", "area^2", "mandal^2", "landmark", "description")
                    .query(req.getQuery())
                    .type(TextQueryType.BestFields)
                    .fuzziness("AUTO")
                )));
            }

            // Geo distance filter
            if (req.getLat() != null && req.getLng() != null) {
                double radius = req.getRadiusKm() != null ? req.getRadiusKm() : 10.0;
                filterQueries.add(Query.of(q -> q.geoDistance(g -> g
                    .field("location")
                    .location(l -> l.latlon(ll -> ll.lat(req.getLat()).lon(req.getLng())))
                    .distance(radius + "km")
                )));
            }

            // Type filter
            if (req.getType() != null && !req.getType().isBlank()) {
                filterQueries.add(Query.of(q -> q.term(t -> t.field("type").value(req.getType()))));
            }

            // Mandal filter
            if (req.getMandal() != null && !req.getMandal().isBlank()) {
                filterQueries.add(Query.of(q -> q.term(t -> t.field("mandal").value(req.getMandal()))));
            }

            // Price range
            if (req.getMinPrice() != null || req.getMaxPrice() != null) {
                filterQueries.add(Query.of(q -> q.range(r -> {
                    r.field("price");
                    if (req.getMinPrice() != null) r.gte(co.elastic.clients.json.JsonData.of(req.getMinPrice()));
                    if (req.getMaxPrice() != null) r.lte(co.elastic.clients.json.JsonData.of(req.getMaxPrice()));
                    return r;
                })));
            }

            // Bedrooms filter
            if (req.getMinBedrooms() != null) {
                filterQueries.add(Query.of(q -> q.range(r ->
                    r.field("bedrooms").gte(co.elastic.clients.json.JsonData.of(req.getMinBedrooms())))));
            }

            // Verified only filter
            if (Boolean.TRUE.equals(req.getVerifiedOnly())) {
                filterQueries.add(Query.of(q -> q.term(t -> t.field("verified").value(true))));
            }

            Query boolQuery = Query.of(q -> q.bool(b -> {
                if (!mustQueries.isEmpty()) b.must(mustQueries);
                b.filter(filterQueries);
                // Boost featured listings
                b.should(Query.of(s -> s.term(t -> t.field("featured").value(true).boost(2.0f))));
                return b;
            }));

            int from = (req.getPage() != null ? req.getPage() : 0) * (req.getSize() != null ? req.getSize() : 20);
            int size = req.getSize() != null ? req.getSize() : 20;

            SearchResponse<PropertyDocument> response = esClient.search(s -> s
                .index("properties")
                .query(boolQuery)
                .from(from)
                .size(size)
                .sort(so -> so.score(sc -> sc.order(SortOrder.Desc))),
                PropertyDocument.class
            );

            return response.hits().hits().stream()
                .map(Hit::source)
                .collect(Collectors.toList());

        } catch (Exception e) {
            log.error("Elasticsearch search failed: {}", e.getMessage());
            return List.of();
        }
    }

    /** Autocomplete — for the search bar suggestions */
    public List<String> autocomplete(String prefix) {
        try {
            SearchResponse<PropertyDocument> response = esClient.search(s -> s
                .index("properties")
                .query(q -> q.multiMatch(m -> m
                    .fields("area^3", "mandal^2", "title^2", "landmark")
                    .query(prefix)
                    .type(TextQueryType.PhrasePrefix)
                ))
                .size(8),
                PropertyDocument.class
            );
            return response.hits().hits().stream()
                .map(h -> h.source() != null ? h.source().getArea() + ", " + h.source().getMandal() : "")
                .distinct()
                .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("Autocomplete failed: {}", e.getMessage());
            return List.of();
        }
    }

    /** Index or update a property in Elasticsearch */
    public void indexProperty(PropertyDocument doc) {
        searchRepository.save(doc);
        log.info("Indexed property: {}", doc.getId());
    }

    /** Remove property from index (when deleted or inactive) */
    public void removeFromIndex(String propertyId) {
        searchRepository.deleteById(propertyId);
        log.info("Removed property from index: {}", propertyId);
    }
}
