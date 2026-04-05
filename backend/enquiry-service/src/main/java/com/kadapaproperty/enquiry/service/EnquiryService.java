package com.kadapaproperty.enquiry.service;

import com.kadapaproperty.enquiry.dto.CreateEnquiryRequest;
import com.kadapaproperty.enquiry.dto.UpdateStatusRequest;
import com.kadapaproperty.enquiry.entity.Enquiry;
import com.kadapaproperty.enquiry.repository.EnquiryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class EnquiryService {

    private final EnquiryRepository enquiryRepository;
    private final KafkaEventPublisher kafkaEventPublisher;
    private final JdbcTemplate jdbcTemplate;

    @Transactional
    public Enquiry createEnquiry(CreateEnquiryRequest req, String buyerId) {
        PropertySnapshot propertySnapshot = resolvePropertySnapshot(req.getPropertyId());

        enquiryRepository.findByPropertyIdAndBuyerId(req.getPropertyId(), buyerId)
            .ifPresent(existing -> {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already enquired about this property.");
            });

        Enquiry enquiry = Enquiry.builder()
            .propertyId(req.getPropertyId())
            .buyerId(buyerId)
            .agentId(propertySnapshot.agentId())
            .buyerName(req.getBuyerName())
            .buyerMobile(req.getBuyerMobile())
            .propertyTitle(firstNonBlank(req.getPropertyTitle(), propertySnapshot.title()))
            .propertyAddress(firstNonBlank(req.getPropertyAddress(), propertySnapshot.displayAddress()))
            .sourcePage(firstNonBlank(req.getSourcePage(), "PROPERTY_DETAIL"))
            .intentType(firstNonBlank(req.getIntentType(), "ENQUIRE"))
            .message(req.getMessage())
            .status(Enquiry.EnquiryStatus.NEW)
            .build();

        Enquiry saved = enquiryRepository.save(enquiry);
        incrementPropertyEnquiries(saved.getPropertyId());

        kafkaEventPublisher.publish("enquiry.created", saved.getId(), Map.of(
            "enquiryId", saved.getId(),
            "propertyId", saved.getPropertyId(),
            "agentId", saved.getAgentId(),
            "buyerName", saved.getBuyerName() != null ? saved.getBuyerName() : "A buyer",
            "buyerMobile", saved.getBuyerMobile() != null ? saved.getBuyerMobile() : "",
            "propertyTitle", saved.getPropertyTitle() != null ? saved.getPropertyTitle() : "",
            "propertyAddress", saved.getPropertyAddress() != null ? saved.getPropertyAddress() : "",
            "intentType", saved.getIntentType() != null ? saved.getIntentType() : "ENQUIRE"
        ));

        log.info("Enquiry created: {} for property: {} by buyer: {}", saved.getId(), req.getPropertyId(), buyerId);
        return saved;
    }

    @Transactional
    public Enquiry updateStatus(String enquiryId, String agentId, UpdateStatusRequest req) {
        Enquiry enquiry = getByIdOrThrow(enquiryId);
        if (!enquiry.getAgentId().equals(agentId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot update this enquiry");
        }

        Enquiry.EnquiryStatus newStatus = Enquiry.EnquiryStatus.valueOf(req.getStatus());
        enquiry.setStatus(newStatus);

        if (req.getNotes() != null) {
            enquiry.setAgentNotes(req.getNotes());
        }

        if (newStatus == Enquiry.EnquiryStatus.DEAL_CLOSED
            || newStatus == Enquiry.EnquiryStatus.NOT_INTERESTED
            || newStatus == Enquiry.EnquiryStatus.LOST) {
            enquiry.setClosedAt(LocalDateTime.now());
            enquiry.setCloseReason(req.getNotes());
        }

        enquiry.setFollowUpCount(enquiry.getFollowUpCount() + 1);
        enquiry.setLastFollowUpAt(LocalDateTime.now());

        Enquiry saved = enquiryRepository.save(enquiry);

        if (newStatus == Enquiry.EnquiryStatus.DEAL_CLOSED) {
            kafkaEventPublisher.publish("deal.closed", saved.getId(), Map.of(
                "enquiryId", saved.getId(),
                "propertyId", saved.getPropertyId(),
                "agentId", saved.getAgentId(),
                "buyerId", saved.getBuyerId()
            ));
        }

        return saved;
    }

    @Transactional(readOnly = true)
    public List<Enquiry> getAgentEnquiries(String agentId) {
        return enquiryRepository.findByAgentIdPrioritised(agentId);
    }

    @Transactional(readOnly = true)
    public List<Enquiry> getBuyerEnquiries(String buyerId) {
        return enquiryRepository.findByBuyerIdOrderByCreatedAtDesc(buyerId);
    }

    @Transactional(readOnly = true)
    public List<Enquiry> getPropertyEnquiries(String propertyId, String agentId) {
        List<Enquiry> list = enquiryRepository.findByPropertyIdOrderByCreatedAtDesc(propertyId);
        if (list.stream().anyMatch(enquiry -> !enquiry.getAgentId().equals(agentId))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot access these enquiries");
        }
        return list;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getAgentStats(String agentId) {
        List<Enquiry> all = enquiryRepository.findByAgentIdOrderByCreatedAtDesc(agentId);
        return Map.of(
            "total", all.size(),
            "newCount", all.stream().filter(enquiry -> enquiry.getStatus() == Enquiry.EnquiryStatus.NEW).count(),
            "contacted", all.stream().filter(enquiry -> enquiry.getStatus() == Enquiry.EnquiryStatus.CONTACTED).count(),
            "negotiating", all.stream().filter(enquiry -> enquiry.getStatus() == Enquiry.EnquiryStatus.NEGOTIATING).count(),
            "dealsClosed", all.stream().filter(enquiry -> enquiry.getStatus() == Enquiry.EnquiryStatus.DEAL_CLOSED).count()
        );
    }

    private Enquiry getByIdOrThrow(String id) {
        return enquiryRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Enquiry not found: " + id));
    }

    private PropertySnapshot resolvePropertySnapshot(String propertyId) {
        List<PropertySnapshot> matches = jdbcTemplate.query("""
            SELECT id,
                   agent_id,
                   title,
                   COALESCE(address, '') AS address,
                   COALESCE(area, '') AS area,
                   COALESCE(mandal, '') AS mandal,
                   status
            FROM properties
            WHERE id = ?
        """, (rs, rowNum) -> new PropertySnapshot(
            rs.getString("id"),
            rs.getString("agent_id"),
            rs.getString("title"),
            rs.getString("address"),
            rs.getString("area"),
            rs.getString("mandal"),
            rs.getString("status")
        ), propertyId);

        if (matches.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found: " + propertyId);
        }

        PropertySnapshot snapshot = matches.get(0);
        if (!"ACTIVE".equalsIgnoreCase(snapshot.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Enquiries are allowed only on active properties");
        }
        return snapshot;
    }

    private void incrementPropertyEnquiries(String propertyId) {
        jdbcTemplate.update(
            "UPDATE properties SET enquiries_count = COALESCE(enquiries_count, 0) + 1 WHERE id = ?",
            propertyId
        );
    }

    private String firstNonBlank(String preferred, String fallback) {
        if (preferred != null && !preferred.isBlank()) {
            return preferred.trim();
        }
        return fallback;
    }

    private record PropertySnapshot(
        String id,
        String agentId,
        String title,
        String address,
        String area,
        String mandal,
        String status
    ) {
        private String displayAddress() {
            if (address != null && !address.isBlank()) {
                return address;
            }
            return List.of(area, mandal).stream()
                .filter(value -> value != null && !value.isBlank())
                .reduce((left, right) -> left + ", " + right)
                .orElse("");
        }
    }
}
