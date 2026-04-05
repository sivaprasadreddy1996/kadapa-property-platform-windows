package com.kadapaproperty.search.repository;

import com.kadapaproperty.search.entity.PropertyDocument;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

public interface PropertySearchRepository extends ElasticsearchRepository<PropertyDocument, String> {
}
