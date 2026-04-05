package com.kadapaproperty.analytics.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service @RequiredArgsConstructor @Slf4j
public class AnalyticsService {

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;

    // ── Platform KPIs (admin dashboard) ───────────────────────────────────

    public Map<String, Object> getPlatformKpis() {
        Map<String, Object> kpis = new LinkedHashMap<>();

        kpis.put("totalListings",    jdbc.queryForObject("SELECT COUNT(*) FROM properties", Long.class));
        kpis.put("activeListings",   jdbc.queryForObject("SELECT COUNT(*) FROM properties WHERE status='ACTIVE'", Long.class));
        kpis.put("soldListings",     jdbc.queryForObject("SELECT COUNT(*) FROM properties WHERE status='SOLD'", Long.class));
        kpis.put("totalUsers",       jdbc.queryForObject("SELECT COUNT(*) FROM users", Long.class));
        kpis.put("buyerCount",       jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE role='BUYER'", Long.class));
        kpis.put("agentCount",       jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE role='AGENT'", Long.class));
        kpis.put("totalEnquiries",   jdbc.queryForObject("SELECT COUNT(*) FROM enquiry", Long.class));
        kpis.put("newEnquiries24h",  jdbc.queryForObject("SELECT COUNT(*) FROM enquiry WHERE created_at > NOW() - INTERVAL '24 hours'", Long.class));
        kpis.put("totalViews",       jdbc.queryForObject("SELECT COALESCE(SUM(views_count),0) FROM properties", Long.class));
        kpis.put("listingsToday",    jdbc.queryForObject("SELECT COUNT(*) FROM properties WHERE created_at > NOW() - INTERVAL '24 hours'", Long.class));

        return kpis;
    }

    // ── Demand Heatmap ─────────────────────────────────────────────────────
    // Returns avg price and count per mandal — frontend renders as heatmap

    public List<Map<String, Object>> getDemandHeatmap() {
        String sql = """
            SELECT mandal,
                   COUNT(*) AS listing_count,
                   AVG(price) AS avg_price,
                   AVG(price_per_sqyd) AS avg_price_sqyd,
                   AVG(latitude) AS center_lat,
                   AVG(longitude) AS center_lng
            FROM properties
            WHERE status='ACTIVE' AND latitude IS NOT NULL
            GROUP BY mandal
            ORDER BY listing_count DESC
        """;
        return jdbc.queryForList(sql);
    }

    // ── Price Trend by Mandal ─────────────────────────────────────────────

    public List<Map<String, Object>> getPriceTrend(String mandal, String propertyType) {
        String sql = """
            SELECT
                DATE_TRUNC('month', created_at) AS month,
                AVG(price_per_sqyd) AS avg_price_sqyd,
                COUNT(*) AS sample_count
            FROM properties
            WHERE mandal = ? AND (? IS NULL OR type = ?)
              AND status IN ('ACTIVE','SOLD')
              AND price_per_sqyd > 0
            GROUP BY DATE_TRUNC('month', created_at)
            ORDER BY month ASC
            LIMIT 12
        """;
        return jdbc.queryForList(sql, mandal, propertyType, propertyType);
    }

    // ── Per-Listing Stats ─────────────────────────────────────────────────

    public Map<String, Object> getListingStats(String propertyId) {
        Map<String, Object> stats = new LinkedHashMap<>();

        stats.put("views",     jdbc.queryForObject("SELECT views_count FROM properties WHERE id=?", Long.class, propertyId));
        stats.put("enquiries", jdbc.queryForObject("SELECT enquiries_count FROM properties WHERE id=?", Long.class, propertyId));
        stats.put("wishlists", jdbc.queryForObject("SELECT wishlist_count FROM properties WHERE id=?", Long.class, propertyId));

        // Enquiry funnel
        List<Map<String, Object>> funnel = jdbc.queryForList(
            "SELECT status, COUNT(*) AS cnt FROM enquiry WHERE property_id=? GROUP BY status", propertyId);
        stats.put("enquiryFunnel", funnel);

        // Days on market
        stats.put("daysOnMarket", jdbc.queryForObject(
            "SELECT EXTRACT(DAY FROM NOW() - created_at) FROM properties WHERE id=?", Long.class, propertyId));

        // Compare to area average
        stats.put("areaAvgPrice", jdbc.queryForObject(
            "SELECT AVG(price_per_sqyd) FROM properties WHERE mandal=(SELECT mandal FROM properties WHERE id=?) AND status='ACTIVE'",
            Double.class, propertyId));

        return stats;
    }

    // ── Agent Performance ─────────────────────────────────────────────────

    public Map<String, Object> getAgentStats(String agentId) {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalListings",   jdbc.queryForObject("SELECT COUNT(*) FROM properties WHERE agent_id=?", Long.class, agentId));
        stats.put("activeListings",  jdbc.queryForObject("SELECT COUNT(*) FROM properties WHERE agent_id=? AND status='ACTIVE'", Long.class, agentId));
        stats.put("dealsClosed",     jdbc.queryForObject("SELECT COUNT(*) FROM properties WHERE agent_id=? AND status='SOLD'", Long.class, agentId));
        stats.put("totalEnquiries",  jdbc.queryForObject("SELECT COUNT(*) FROM enquiry WHERE agent_id=?", Long.class, agentId));
        stats.put("openEnquiries",   jdbc.queryForObject("SELECT COUNT(*) FROM enquiry WHERE agent_id=? AND status='NEW'", Long.class, agentId));
        stats.put("totalViews",      jdbc.queryForObject("SELECT COALESCE(SUM(views_count),0) FROM properties WHERE agent_id=?", Long.class, agentId));
        return stats;
    }

    // ── Area Price Index ──────────────────────────────────────────────────

    public List<Map<String, Object>> getAreaPriceIndex() {
        return jdbc.queryForList("""
            SELECT mandal, property_type, avg_price_sqyd, sample_count, computed_at
            FROM area_price_index
            ORDER BY mandal, property_type
        """);
    }

    // ── Kafka: recompute area index on new property ────────────────────────

    @KafkaListener(topics = {"property.created", "property.sold"}, groupId = "analytics-service")
    @Transactional
    public void onPropertyEvent(String payload) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> event = objectMapper.readValue(payload, Map.class);
            String mandal = (String) event.getOrDefault("mandal", "");
            String type   = (String) event.getOrDefault("type", "");
            if (mandal.isBlank()) return;

            // Recompute average for this mandal+type
            jdbc.update("""
                INSERT INTO area_price_index (mandal, area, property_type, avg_price_sqyd, sample_count, computed_at)
                SELECT mandal, area, type,
                       AVG(price_per_sqyd),
                       COUNT(*),
                       NOW()
                FROM properties
                WHERE mandal=? AND type=? AND status IN ('ACTIVE','SOLD') AND price_per_sqyd > 0
                GROUP BY mandal, area, type
                ON CONFLICT (mandal, area, property_type)
                DO UPDATE SET avg_price_sqyd=EXCLUDED.avg_price_sqyd,
                              sample_count=EXCLUDED.sample_count,
                              computed_at=NOW()
            """, mandal, type);

            log.debug("Area price index updated for {}/{}", mandal, type);
        } catch (Exception e) {
            log.error("Analytics event error: {}", e.getMessage());
        }
    }
}
