package com.kadapaproperty.property.repository;

import com.kadapaproperty.property.entity.Property;
import com.kadapaproperty.property.dto.LocalityInsightResponse;
import com.kadapaproperty.property.dto.PropertyTypeCountResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface PropertyRepository extends JpaRepository<Property, String>, JpaSpecificationExecutor<Property> {

    Page<Property> findByStatusAndMandal(Property.PropertyStatus status, String mandal, Pageable pageable);

    Page<Property> findByStatusAndType(Property.PropertyStatus status, Property.PropertyType type, Pageable pageable);

    Page<Property> findByStatus(Property.PropertyStatus status, Pageable pageable);

    long countByStatus(Property.PropertyStatus status);

    long countByStatusAndFeaturedTrue(Property.PropertyStatus status);

    long countByStatusAndVerifiedTrue(Property.PropertyStatus status);

    @Query("SELECT COUNT(DISTINCT p.mandal) FROM Property p WHERE p.status = :status")
    long countDistinctMandalsByStatus(@Param("status") Property.PropertyStatus status);

    @Query("SELECT p FROM Property p WHERE p.status = 'ACTIVE' " +
           "AND p.price BETWEEN :minPrice AND :maxPrice " +
           "AND (:type IS NULL OR p.type = :type) " +
           "AND (:mandal IS NULL OR p.mandal = :mandal) " +
           "ORDER BY p.featured DESC, p.createdAt DESC")
    Page<Property> searchProperties(@Param("minPrice") BigDecimal minPrice,
                                    @Param("maxPrice") BigDecimal maxPrice,
                                    @Param("type") Property.PropertyType type,
                                    @Param("mandal") String mandal,
                                    Pageable pageable);

    // Geo radius search using Haversine formula
    @Query(value = "SELECT * FROM properties p WHERE p.status = 'ACTIVE' " +
           "AND (6371 * acos(cos(radians(:lat)) * cos(radians(p.latitude)) * " +
           "cos(radians(p.longitude) - radians(:lng)) + " +
           "sin(radians(:lat)) * sin(radians(p.latitude)))) < :radiusKm " +
           "ORDER BY p.featured DESC, p.created_at DESC LIMIT :limit", nativeQuery = true)
    List<Property> findWithinRadius(@Param("lat") double lat,
                                    @Param("lng") double lng,
                                    @Param("radiusKm") double radiusKm,
                                    @Param("limit") int limit);

    List<Property> findByAgentIdAndStatus(String agentId, Property.PropertyStatus status);

    @Modifying
    @Query("UPDATE Property p SET p.viewsCount = p.viewsCount + 1 WHERE p.id = :id")
    void incrementViews(@Param("id") String id);

    @Query("SELECT p FROM Property p WHERE p.status = 'ACTIVE' AND p.featured = true " +
           "ORDER BY p.createdAt DESC")
    List<Property> findFeaturedProperties(Pageable pageable);

    List<Property> findByAgentId(String agentId);

    @Query("""
        SELECT new com.kadapaproperty.property.dto.PropertyTypeCountResponse(
            p.type,
            COUNT(p)
        )
        FROM Property p
        WHERE p.status = 'ACTIVE'
        GROUP BY p.type
        ORDER BY COUNT(p) DESC
    """)
    List<PropertyTypeCountResponse> countActiveListingsByType();

    @Query("""
        SELECT new com.kadapaproperty.property.dto.LocalityInsightResponse(
            p.mandal,
            MAX(p.district),
            COUNT(p),
            SUM(CASE WHEN p.featured = true THEN 1 ELSE 0 END),
            COALESCE(AVG(p.price), 0),
            COALESCE(AVG(p.pricePerSqyd), 0),
            COALESCE(MIN(p.price), 0),
            COALESCE(MAX(p.price), 0)
        )
        FROM Property p
        WHERE p.status = 'ACTIVE'
          AND p.mandal IS NOT NULL
          AND p.mandal <> ''
        GROUP BY p.mandal
        ORDER BY COUNT(p) DESC, COALESCE(AVG(p.pricePerSqyd), 0) DESC
    """)
    List<LocalityInsightResponse> findLocalityInsights(Pageable pageable);

    @Query("""
        SELECT new com.kadapaproperty.property.dto.LocalityInsightResponse(
            p.mandal,
            MAX(p.district),
            COUNT(p),
            SUM(CASE WHEN p.featured = true THEN 1 ELSE 0 END),
            COALESCE(AVG(p.price), 0),
            COALESCE(AVG(p.pricePerSqyd), 0),
            COALESCE(MIN(p.price), 0),
            COALESCE(MAX(p.price), 0)
        )
        FROM Property p
        WHERE p.status = 'ACTIVE'
          AND p.mandal = :mandal
        GROUP BY p.mandal
    """)
    Optional<LocalityInsightResponse> summarizeActiveLocality(@Param("mandal") String mandal);
}
