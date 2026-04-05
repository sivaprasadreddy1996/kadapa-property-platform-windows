package com.kadapaproperty.visit.service;

import com.kadapaproperty.visit.dto.FeedbackRequest;
import com.kadapaproperty.visit.dto.ScheduleVisitRequest;
import com.kadapaproperty.visit.dto.UpdateVisitRequest;
import com.kadapaproperty.visit.dto.VisitAvailabilityResponse;
import com.kadapaproperty.visit.entity.SiteVisit;
import com.kadapaproperty.visit.repository.VisitRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class VisitService {

    private final VisitRepository visitRepository;
    private final KafkaEventPublisher kafkaEventPublisher;
    private final JdbcTemplate jdbcTemplate;

    @Transactional
    public SiteVisit scheduleVisit(ScheduleVisitRequest req, String buyerId) {
        if (req.getScheduledAt() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "scheduledAt is required");
        }
        if (req.getScheduledAt().isBefore(LocalDateTime.now().plusHours(2))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Visits must be scheduled at least 2 hours in advance");
        }

        VisitContext visitContext = resolveVisitContext(req);

        List<SiteVisit> conflicts = visitRepository.findAgentVisitsInRange(
            visitContext.agentId(),
            req.getScheduledAt().minusMinutes(30),
            req.getScheduledAt().plusMinutes(30)
        );
        if (!conflicts.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Agent has another visit around this time. Please choose a different slot.");
        }

        SiteVisit visit = visitRepository.save(SiteVisit.builder()
            .enquiryId(visitContext.enquiryId())
            .propertyId(visitContext.propertyId())
            .buyerId(buyerId)
            .agentId(visitContext.agentId())
            .buyerName(firstNonBlank(req.getBuyerName(), visitContext.buyerName()))
            .buyerMobile(firstNonBlank(req.getBuyerMobile(), visitContext.buyerMobile()))
            .propertyTitle(firstNonBlank(req.getPropertyTitle(), visitContext.propertyTitle()))
            .propertyAddress(firstNonBlank(req.getPropertyAddress(), visitContext.propertyAddress()))
            .scheduledAt(req.getScheduledAt())
            .build());

        markEnquiryStatus(visit.getEnquiryId(), "VISIT_SCHEDULED");

        kafkaEventPublisher.publish("visit.scheduled", visit.getId(), Map.of(
            "visitId", visit.getId(),
            "propertyId", visit.getPropertyId(),
            "propertyTitle", visit.getPropertyTitle() != null ? visit.getPropertyTitle() : "",
            "propertyAddress", visit.getPropertyAddress() != null ? visit.getPropertyAddress() : "",
            "agentId", visit.getAgentId(),
            "agentMobile", visit.getAgentMobile() != null ? visit.getAgentMobile() : "",
            "buyerMobile", visit.getBuyerMobile() != null ? visit.getBuyerMobile() : "",
            "scheduledAt", visit.getScheduledAt().toString()
        ));

        log.info("Visit scheduled: {} at {}", visit.getId(), visit.getScheduledAt());
        return visit;
    }

    @Transactional
    public SiteVisit updateStatus(String visitId, String actorId, UpdateVisitRequest req) {
        SiteVisit visit = getByIdOrThrow(visitId);

        if (!visit.getAgentId().equals(actorId) && !visit.getBuyerId().equals(actorId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot update this visit");
        }

        visit.setStatus(SiteVisit.VisitStatus.valueOf(req.getStatus()));

        if ("COMPLETED".equals(req.getStatus())) {
            visit.setCompletedAt(LocalDateTime.now());
            if (req.getNotes() != null) {
                visit.setAgentNotes(req.getNotes());
            }
            markEnquiryStatus(visit.getEnquiryId(), "VISIT_DONE");
            kafkaEventPublisher.publish("visit.completed", visitId, Map.of(
                "visitId", visitId,
                "propertyId", visit.getPropertyId(),
                "buyerId", visit.getBuyerId(),
                "agentId", visit.getAgentId()
            ));
        }

        if ("CANCELLED".equals(req.getStatus())) {
            visit.setCancellationReason(req.getNotes());
            markEnquiryStatus(visit.getEnquiryId(), "CONTACTED");
        }

        return visitRepository.save(visit);
    }

    @Transactional
    public SiteVisit submitFeedback(String visitId, String buyerId, FeedbackRequest req) {
        SiteVisit visit = getByIdOrThrow(visitId);
        if (!visit.getBuyerId().equals(buyerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot submit feedback for this visit");
        }
        visit.setBuyerFeedback(req.getFeedback());
        visit.setBuyerRating(req.getRating());
        return visitRepository.save(visit);
    }

    public List<SiteVisit> getAgentVisits(String agentId) {
        return visitRepository.findByAgentIdOrderByScheduledAtAsc(agentId);
    }

    public List<SiteVisit> getBuyerVisits(String buyerId) {
        return visitRepository.findByBuyerIdOrderByScheduledAtAsc(buyerId);
    }

    @Transactional(readOnly = true)
    public VisitAvailabilityResponse getAvailability(String propertyId, String from, String to) {
        PropertySnapshot property = resolvePropertySnapshot(propertyId);
        LocalDateTime windowStart = parseDateOrDefault(from, LocalDateTime.now());
        LocalDateTime windowEnd = parseDateOrDefault(to, windowStart.plusDays(7));

        if (windowEnd.isBefore(windowStart)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "to must be after from");
        }

        List<LocalDateTime> busySlots = visitRepository.findBusyVisits(property.agentId(), windowStart, windowEnd)
            .stream()
            .map(SiteVisit::getScheduledAt)
            .toList();

        return VisitAvailabilityResponse.builder()
            .propertyId(propertyId)
            .agentId(property.agentId())
            .windowStart(windowStart)
            .windowEnd(windowEnd)
            .busySlots(busySlots)
            .build();
    }

    @Scheduled(fixedDelay = 900_000)
    @Transactional
    public void sendReminders() {
        LocalDateTime now = LocalDateTime.now();
        List<SiteVisit> upcoming = visitRepository.findVisitsNeedingHourReminder(now, now.plusHours(1));
        for (SiteVisit visit : upcoming) {
            kafkaEventPublisher.publish("visit.reminder", visit.getId(), Map.of(
                "visitId", visit.getId(),
                "buyerMobile", visit.getBuyerMobile() != null ? visit.getBuyerMobile() : "",
                "agentMobile", visit.getAgentMobile() != null ? visit.getAgentMobile() : "",
                "scheduledAt", visit.getScheduledAt().toString(),
                "propertyTitle", visit.getPropertyTitle() != null ? visit.getPropertyTitle() : ""
            ));
            visit.setReminderSent1h(true);
            visitRepository.save(visit);
            log.info("Reminder sent for visit: {}", visit.getId());
        }
    }

    private SiteVisit getByIdOrThrow(String id) {
        return visitRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Visit not found: " + id));
    }

    private VisitContext resolveVisitContext(ScheduleVisitRequest req) {
        if (req.getEnquiryId() != null && !req.getEnquiryId().isBlank()) {
            return resolveFromEnquiry(req.getEnquiryId());
        }
        if (req.getPropertyId() != null && !req.getPropertyId().isBlank()) {
            PropertySnapshot property = resolvePropertySnapshot(req.getPropertyId());
            return new VisitContext(
                null,
                property.id(),
                property.agentId(),
                null,
                null,
                property.title(),
                property.displayAddress()
            );
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Either enquiryId or propertyId is required");
    }

    private VisitContext resolveFromEnquiry(String enquiryId) {
        List<VisitContext> matches = jdbcTemplate.query("""
            SELECT e.id,
                   e.property_id,
                   e.agent_id,
                   COALESCE(e.buyer_name, '') AS buyer_name,
                   COALESCE(e.buyer_mobile, '') AS buyer_mobile,
                   COALESCE(e.property_title, p.title, '') AS property_title,
                   COALESCE(e.property_address, p.address, '') AS property_address
            FROM enquiry e
            LEFT JOIN properties p ON p.id = e.property_id
            WHERE e.id = ?
        """, (rs, rowNum) -> new VisitContext(
            rs.getString("id"),
            rs.getString("property_id"),
            rs.getString("agent_id"),
            rs.getString("buyer_name"),
            rs.getString("buyer_mobile"),
            rs.getString("property_title"),
            rs.getString("property_address")
        ), enquiryId);

        if (matches.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Enquiry not found: " + enquiryId);
        }
        return matches.get(0);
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
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Visits are allowed only on active properties");
        }
        return snapshot;
    }

    private void markEnquiryStatus(String enquiryId, String status) {
        if (enquiryId == null || enquiryId.isBlank()) {
            return;
        }
        jdbcTemplate.update(
            "UPDATE enquiry SET status = ?, updated_at = NOW(), last_follow_up_at = NOW() WHERE id = ?",
            status,
            enquiryId
        );
    }

    private String firstNonBlank(String preferred, String fallback) {
        if (preferred != null && !preferred.isBlank()) {
            return preferred.trim();
        }
        return fallback;
    }

    private LocalDateTime parseDateOrDefault(String value, LocalDateTime defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            return LocalDateTime.parse(value);
        } catch (DateTimeParseException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid date-time value: " + value);
        }
    }

    private record VisitContext(
        String enquiryId,
        String propertyId,
        String agentId,
        String buyerName,
        String buyerMobile,
        String propertyTitle,
        String propertyAddress
    ) {}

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
