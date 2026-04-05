package com.kadapaproperty.property.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kadapaproperty.property.dto.FeatureFlagsResponse;
import com.kadapaproperty.property.dto.PurchaseJourneyChecklistItem;
import com.kadapaproperty.property.dto.PurchaseJourneyMilestoneItem;
import com.kadapaproperty.property.dto.PurchaseJourneyResponse;
import com.kadapaproperty.property.dto.StartPurchaseJourneyRequest;
import com.kadapaproperty.property.dto.UpdatePurchaseJourneyItemRequest;
import com.kadapaproperty.property.dto.UpdatePurchaseJourneyRequest;
import com.kadapaproperty.property.entity.Property;
import com.kadapaproperty.property.entity.PurchaseJourney;
import com.kadapaproperty.property.repository.PropertyRepository;
import com.kadapaproperty.property.repository.PurchaseJourneyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PurchaseJourneyService {

    private final PurchaseJourneyRepository purchaseJourneyRepository;
    private final PropertyRepository propertyRepository;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;
    private final KafkaEventPublisher kafkaEventPublisher;

    @Value("${app.features.purchase-journey.enabled:true}")
    private boolean purchaseJourneyEnabled;

    public FeatureFlagsResponse getFeatureFlags() {
        return FeatureFlagsResponse.builder()
            .purchaseJourneyEnabled(purchaseJourneyEnabled)
            .legalChecklistEnabled(purchaseJourneyEnabled)
            .registrationWorkflowEnabled(purchaseJourneyEnabled)
            .milestonePaymentsEnabled(purchaseJourneyEnabled)
            .build();
    }

    @Transactional(readOnly = true)
    public PurchaseJourneyResponse getJourneyForProperty(String propertyId, String actorId, String actorRole) {
        ensureFeatureEnabled();
        List<PurchaseJourney> matches;
        if (isAdmin(actorRole)) {
            matches = purchaseJourneyRepository.findByPropertyIdOrderByUpdatedAtDesc(propertyId);
        } else if (isAgentSideRole(actorRole)) {
            matches = purchaseJourneyRepository.findByPropertyIdAndAgentIdOrderByUpdatedAtDesc(propertyId, actorId);
        } else {
            matches = purchaseJourneyRepository.findByPropertyIdAndBuyerId(propertyId, actorId)
                .map(List::of)
                .orElse(List.of());
        }

        if (matches.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Purchase journey not found");
        }
        if (matches.size() > 1) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Multiple purchase journeys found for this property. Open a specific deal from the dashboard."
            );
        }

        PurchaseJourney journey = matches.get(0);
        ensureActor(journey, actorId, actorRole);
        return toResponse(journey);
    }

    @Transactional(readOnly = true)
    public PurchaseJourneyResponse getJourneyById(String journeyId, String actorId, String actorRole) {
        ensureFeatureEnabled();
        PurchaseJourney journey = getJourneyOrThrow(journeyId);
        ensureActor(journey, actorId, actorRole);
        return toResponse(journey);
    }

    @Transactional(readOnly = true)
    public List<PurchaseJourneyResponse> getJourneysForActor(String actorId, String actorRole) {
        ensureFeatureEnabled();
        if (!isAdmin(actorRole) && (actorId == null || actorId.isBlank())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Login is required to view purchase journeys");
        }

        List<PurchaseJourney> journeys;
        if (isAdmin(actorRole)) {
            journeys = purchaseJourneyRepository.findAllByOrderByUpdatedAtDesc();
        } else if (isAgentSideRole(actorRole)) {
            journeys = purchaseJourneyRepository.findByAgentIdOrderByUpdatedAtDesc(actorId);
        } else {
            journeys = purchaseJourneyRepository.findByBuyerIdOrderByUpdatedAtDesc(actorId);
        }

        return journeys.stream()
            .map(this::toResponse)
            .collect(Collectors.toList());
    }

    @Transactional
    public PurchaseJourneyResponse startJourney(
            String propertyId,
            String buyerId,
            String buyerRole,
            StartPurchaseJourneyRequest req) {

        ensureFeatureEnabled();
        if (buyerId == null || buyerId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Login is required to start a purchase journey");
        }

        Optional<PurchaseJourney> existing = purchaseJourneyRepository.findByPropertyIdAndBuyerId(propertyId, buyerId);
        if (existing.isPresent()) {
            return toResponse(existing.get());
        }

        Property property = propertyRepository.findById(propertyId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found: " + propertyId));

        if (property.getStatus() != Property.PropertyStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Purchase journey is available only for active properties");
        }

        UserSnapshot buyer = resolveUserSnapshot(buyerId).orElseGet(() -> new UserSnapshot(buyerId, "Buyer", "", "", "BUYER"));
        UserSnapshot agent = resolveUserSnapshot(property.getAgentId()).orElseGet(() -> new UserSnapshot(
            property.getAgentId(),
            "Property Advisor",
            "",
            "",
            "AGENT"
        ));

        BigDecimal agreedPrice = req.getAgreedPrice() != null ? req.getAgreedPrice() : property.getPrice();
        LocalDate agreementDate = req.getAgreementTargetDate() != null ? req.getAgreementTargetDate() : LocalDate.now().plusDays(7);
        LocalDate registrationDate = req.getRegistrationTargetDate() != null ? req.getRegistrationTargetDate() : LocalDate.now().plusDays(30);
        boolean notificationsEnabled = req.getNotificationsEnabled() == null || req.getNotificationsEnabled();

        PurchaseJourney saved = purchaseJourneyRepository.save(PurchaseJourney.builder()
            .propertyId(property.getId())
            .propertyTitle(property.getTitle())
            .propertyAddress(firstNonBlank(property.getAddress(), joinAddress(property.getArea(), property.getMandal(), property.getDistrict())))
            .buyerId(buyerId)
            .buyerName(firstNonBlank(buyer.name(), "Buyer"))
            .buyerMobile(buyer.mobile())
            .agentId(property.getAgentId())
            .agentName(firstNonBlank(agent.name(), "Property Advisor"))
            .agentMobile(agent.mobile())
            .enquiryId(req.getEnquiryId())
            .listingPrice(property.getPrice())
            .agreedPrice(agreedPrice)
            .totalPaid(BigDecimal.ZERO)
            .stage(PurchaseJourney.PurchaseStage.DECISION)
            .status(PurchaseJourney.JourneyStatus.ACTIVE)
            .nextAction(firstNonBlank(req.getNextAction(), "Confirm agreement terms, verify title documents and plan the first 25% milestone payment."))
            .notificationsEnabled(notificationsEnabled)
            .agreementTargetDate(agreementDate)
            .registrationTargetDate(registrationDate)
            .documentsJson(writeValue(buildDocumentChecklist(property)))
            .legalTasksJson(writeValue(buildLegalChecklist()))
            .milestonesJson(writeValue(buildMilestones(agreedPrice, agreementDate, registrationDate)))
            .build());

        kafkaEventPublisher.publish("purchase.journey.started", saved.getId(), Map.ofEntries(
            Map.entry("journeyId", saved.getId()),
            Map.entry("propertyId", saved.getPropertyId()),
            Map.entry("propertyTitle", saved.getPropertyTitle()),
            Map.entry("buyerId", saved.getBuyerId()),
            Map.entry("buyerName", saved.getBuyerName() != null ? saved.getBuyerName() : "Buyer"),
            Map.entry("buyerMobile", saved.getBuyerMobile() != null ? saved.getBuyerMobile() : ""),
            Map.entry("buyerFcmToken", buyer.fcmToken() != null ? buyer.fcmToken() : ""),
            Map.entry("agentId", saved.getAgentId()),
            Map.entry("agentName", saved.getAgentName() != null ? saved.getAgentName() : "Property Advisor"),
            Map.entry("agentMobile", saved.getAgentMobile() != null ? saved.getAgentMobile() : ""),
            Map.entry("agentFcmToken", agent.fcmToken() != null ? agent.fcmToken() : ""),
            Map.entry("agreedPrice", saved.getAgreedPrice())
        ));

        log.info("Purchase journey started for property {} by buyer {}", propertyId, buyerId);
        return toResponse(saved);
    }

    @Transactional
    public PurchaseJourneyResponse updateJourney(
            String journeyId,
            String actorId,
            String actorRole,
            UpdatePurchaseJourneyRequest req) {

        ensureFeatureEnabled();
        PurchaseJourney journey = getJourneyOrThrow(journeyId);
        ensureActor(journey, actorId, actorRole);
        ensureJourneyEditable(journey);

        BigDecimal previousAgreedPrice = journey.getAgreedPrice();
        if (req.getAgreedPrice() != null && req.getAgreedPrice().compareTo(BigDecimal.ZERO) > 0) {
            journey.setAgreedPrice(req.getAgreedPrice());
            if (journey.getTotalPaid() == null || journey.getTotalPaid().compareTo(BigDecimal.ZERO) == 0) {
                journey.setMilestonesJson(writeValue(buildMilestones(
                    req.getAgreedPrice(),
                    req.getAgreementTargetDate() != null ? req.getAgreementTargetDate() : journey.getAgreementTargetDate(),
                    req.getRegistrationTargetDate() != null ? req.getRegistrationTargetDate() : journey.getRegistrationTargetDate()
                )));
            }
        }

        if (req.getAgreementTargetDate() != null) {
            journey.setAgreementTargetDate(req.getAgreementTargetDate());
        }
        if (req.getRegistrationTargetDate() != null) {
            journey.setRegistrationTargetDate(req.getRegistrationTargetDate());
        }
        if (req.getNotificationsEnabled() != null) {
            journey.setNotificationsEnabled(req.getNotificationsEnabled());
        }
        if (req.getNextAction() != null && !req.getNextAction().isBlank()) {
            journey.setNextAction(req.getNextAction().trim());
        }
        if (req.getStage() != null && !req.getStage().isBlank()) {
            journey.setStage(parseStage(req.getStage()));
        }
        if (req.getStatus() != null && !req.getStatus().isBlank()) {
            journey.setStatus(parseJourneyStatus(req.getStatus()));
        }

        if (journey.getStage() == PurchaseJourney.PurchaseStage.COMPLETED
            || journey.getStatus() == PurchaseJourney.JourneyStatus.COMPLETED) {
            markJourneyCompleted(journey);
        }

        PurchaseJourney saved = purchaseJourneyRepository.save(journey);

        if (req.getAgreedPrice() != null && previousAgreedPrice != null && previousAgreedPrice.compareTo(req.getAgreedPrice()) != 0) {
            log.info("Purchase journey {} agreed price changed from {} to {}", journeyId, previousAgreedPrice, req.getAgreedPrice());
        }

        return toResponse(saved);
    }

    @Transactional
    public PurchaseJourneyResponse updateDocumentStatus(
            String journeyId,
            String actorId,
            String actorRole,
            String documentKey,
            UpdatePurchaseJourneyItemRequest req) {

        PurchaseJourney journey = getJourneyOrThrow(journeyId);
        ensureActor(journey, actorId, actorRole);
        ensureJourneyEditable(journey);
        List<PurchaseJourneyChecklistItem> documents = readChecklist(journey.getDocumentsJson());
        updateChecklistItem(documents, documentKey, req);
        autoAdvanceFromDocuments(journey, documents);
        journey.setDocumentsJson(writeValue(documents));
        return toResponse(purchaseJourneyRepository.save(journey));
    }

    @Transactional
    public PurchaseJourneyResponse updateLegalTaskStatus(
            String journeyId,
            String actorId,
            String actorRole,
            String taskKey,
            UpdatePurchaseJourneyItemRequest req) {

        PurchaseJourney journey = getJourneyOrThrow(journeyId);
        ensureActor(journey, actorId, actorRole);
        ensureJourneyEditable(journey);
        List<PurchaseJourneyChecklistItem> legalTasks = readChecklist(journey.getLegalTasksJson());
        updateChecklistItem(legalTasks, taskKey, req);
        autoAdvanceFromLegalTasks(journey, legalTasks);
        journey.setLegalTasksJson(writeValue(legalTasks));
        return toResponse(purchaseJourneyRepository.save(journey));
    }

    @Transactional
    public PurchaseJourneyResponse updateMilestoneStatus(
            String journeyId,
            String actorId,
            String actorRole,
            String milestoneKey,
            UpdatePurchaseJourneyItemRequest req) {

        PurchaseJourney journey = getJourneyOrThrow(journeyId);
        ensureActor(journey, actorId, actorRole);
        ensureJourneyEditable(journey);
        List<PurchaseJourneyMilestoneItem> milestones = readMilestones(journey.getMilestonesJson());
        PurchaseJourneyMilestoneItem milestone = milestones.stream()
            .filter(item -> item.getKey().equalsIgnoreCase(milestoneKey))
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Milestone not found: " + milestoneKey));

        String nextStatus = normalizeStatus(req.getStatus(), milestone.getStatus());
        milestone.setStatus(nextStatus);
        milestone.setNote(req.getNote());
        milestone.setUpdatedAt(LocalDateTime.now());
        if ("PAID".equalsIgnoreCase(nextStatus)) {
            milestone.setPaidAt(LocalDateTime.now());
        } else {
            milestone.setPaidAt(null);
        }

        milestones.sort(Comparator.comparing(PurchaseJourneyMilestoneItem::getPercentage));
        journey.setMilestonesJson(writeValue(milestones));
        journey.setTotalPaid(milestones.stream()
            .filter(item -> "PAID".equalsIgnoreCase(item.getStatus()))
            .map(PurchaseJourneyMilestoneItem::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add));

        if (journey.getTotalPaid().compareTo(BigDecimal.ZERO) > 0
            && journey.getStage().ordinal() < PurchaseJourney.PurchaseStage.PAYMENT_PLAN.ordinal()) {
            journey.setStage(PurchaseJourney.PurchaseStage.PAYMENT_PLAN);
        }
        if (milestones.stream().allMatch(item -> "PAID".equalsIgnoreCase(item.getStatus()))
            && journey.getStage().ordinal() < PurchaseJourney.PurchaseStage.REGISTRATION.ordinal()) {
            journey.setStage(PurchaseJourney.PurchaseStage.REGISTRATION);
        }

        return toResponse(purchaseJourneyRepository.save(journey));
    }

    @Transactional
    public PurchaseJourneyResponse sendMilestoneReminder(
            String journeyId,
            String actorId,
            String actorRole,
            String milestoneKey) {

        PurchaseJourney journey = getJourneyOrThrow(journeyId);
        ensureActor(journey, actorId, actorRole);
        ensureJourneyEditable(journey);

        if (!journey.isNotificationsEnabled()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Notifications are disabled for this purchase journey");
        }

        List<PurchaseJourneyMilestoneItem> milestones = readMilestones(journey.getMilestonesJson());
        PurchaseJourneyMilestoneItem milestone = milestones.stream()
            .filter(item -> item.getKey().equalsIgnoreCase(milestoneKey))
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Milestone not found: " + milestoneKey));

        if ("PAID".equalsIgnoreCase(milestone.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This milestone is already recorded as paid");
        }

        milestone.setStatus("REMINDER_SENT");
        milestone.setReminderCount((milestone.getReminderCount() == null ? 0 : milestone.getReminderCount()) + 1);
        milestone.setLastReminderAt(LocalDateTime.now());
        milestone.setUpdatedAt(LocalDateTime.now());
        journey.setMilestonesJson(writeValue(milestones));

        kafkaEventPublisher.publish("purchase.milestone.reminder", journey.getId(), Map.of(
            "journeyId", journey.getId(),
            "propertyTitle", journey.getPropertyTitle(),
            "buyerName", journey.getBuyerName() != null ? journey.getBuyerName() : "Buyer",
            "buyerMobile", journey.getBuyerMobile() != null ? journey.getBuyerMobile() : "",
            "buyerFcmToken", resolveUserSnapshot(journey.getBuyerId()).map(UserSnapshot::fcmToken).orElse(""),
            "milestoneKey", milestone.getKey(),
            "milestoneLabel", milestone.getLabel(),
            "milestoneAmount", milestone.getAmount(),
            "dueLabel", milestone.getDueLabel() != null ? milestone.getDueLabel() : "",
            "registrationTargetDate", journey.getRegistrationTargetDate() != null ? journey.getRegistrationTargetDate().toString() : ""
        ));

        return toResponse(purchaseJourneyRepository.save(journey));
    }

    @Transactional
    public PurchaseJourneyResponse completeJourney(String journeyId, String actorId, String actorRole) {
        PurchaseJourney journey = getJourneyOrThrow(journeyId);
        ensureActor(journey, actorId, actorRole);
        ensureJourneyEditable(journey);

        List<PurchaseJourneyChecklistItem> documents = readChecklist(journey.getDocumentsJson());
        List<PurchaseJourneyChecklistItem> legalTasks = readChecklist(journey.getLegalTasksJson());
        List<PurchaseJourneyMilestoneItem> milestones = readMilestones(journey.getMilestonesJson());

        if (!requiredChecklistReady(documents) || !requiredChecklistReady(legalTasks)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Complete all required document and legal steps before closing the purchase journey"
            );
        }
        if (milestones.stream().anyMatch(item -> !"PAID".equalsIgnoreCase(item.getStatus()))) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Record all payment milestones before marking registration complete"
            );
        }

        markJourneyCompleted(journey);
        PurchaseJourney saved = purchaseJourneyRepository.save(journey);

        kafkaEventPublisher.publish("purchase.completed", saved.getId(), Map.of(
            "journeyId", saved.getId(),
            "propertyId", saved.getPropertyId(),
            "propertyTitle", saved.getPropertyTitle(),
            "buyerName", saved.getBuyerName() != null ? saved.getBuyerName() : "Buyer",
            "buyerMobile", saved.getBuyerMobile() != null ? saved.getBuyerMobile() : "",
            "agentName", saved.getAgentName() != null ? saved.getAgentName() : "Property Advisor",
            "agentMobile", saved.getAgentMobile() != null ? saved.getAgentMobile() : ""
        ));

        return toResponse(saved);
    }

    private void markJourneyCompleted(PurchaseJourney journey) {
        journey.setStage(PurchaseJourney.PurchaseStage.COMPLETED);
        journey.setStatus(PurchaseJourney.JourneyStatus.COMPLETED);
        if (journey.getCompletedAt() == null) {
            journey.setCompletedAt(LocalDateTime.now());
        }

        propertyRepository.findById(journey.getPropertyId()).ifPresent(property -> {
            if (property.getStatus() != Property.PropertyStatus.SOLD) {
                property.setStatus(Property.PropertyStatus.SOLD);
                propertyRepository.save(property);
            }
        });
    }

    private PurchaseJourney getJourneyOrThrow(String journeyId) {
        ensureFeatureEnabled();
        return purchaseJourneyRepository.findById(journeyId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Purchase journey not found: " + journeyId));
    }

    private void ensureFeatureEnabled() {
        if (!purchaseJourneyEnabled) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Purchase journey is disabled");
        }
    }

    private void ensureActor(PurchaseJourney journey, String actorId, String actorRole) {
        boolean actorMatches = actorId != null
            && (actorId.equals(journey.getBuyerId()) || actorId.equals(journey.getAgentId()));
        boolean admin = isAdmin(actorRole);
        if (!actorMatches && !admin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot access this purchase journey");
        }
    }

    private boolean isAdmin(String actorRole) {
        return actorRole != null && "ADMIN".equalsIgnoreCase(actorRole);
    }

    private boolean isAgentSideRole(String actorRole) {
        return actorRole != null
            && ("AGENT".equalsIgnoreCase(actorRole) || "SELLER".equalsIgnoreCase(actorRole));
    }

    private void ensureJourneyEditable(PurchaseJourney journey) {
        if (journey.getStatus() == PurchaseJourney.JourneyStatus.COMPLETED
            || journey.getStage() == PurchaseJourney.PurchaseStage.COMPLETED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This purchase journey is already completed");
        }
        if (journey.getStatus() == PurchaseJourney.JourneyStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This purchase journey has been cancelled");
        }
    }

    private PurchaseJourney.PurchaseStage parseStage(String stage) {
        try {
            return PurchaseJourney.PurchaseStage.valueOf(stage.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid purchase stage: " + stage);
        }
    }

    private PurchaseJourney.JourneyStatus parseJourneyStatus(String status) {
        try {
            return PurchaseJourney.JourneyStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid purchase journey status: " + status);
        }
    }

    private void updateChecklistItem(List<PurchaseJourneyChecklistItem> items, String key, UpdatePurchaseJourneyItemRequest req) {
        PurchaseJourneyChecklistItem item = items.stream()
            .filter(candidate -> candidate.getKey().equalsIgnoreCase(key))
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Checklist item not found: " + key));
        item.setStatus(normalizeStatus(req.getStatus(), item.getStatus()));
        item.setNote(req.getNote());
        item.setUpdatedAt(LocalDateTime.now());
    }

    private String normalizeStatus(String requestedStatus, String fallback) {
        return requestedStatus != null && !requestedStatus.isBlank()
            ? requestedStatus.trim().toUpperCase()
            : fallback;
    }

    private boolean requiredChecklistReady(List<PurchaseJourneyChecklistItem> items) {
        return items.stream()
            .filter(PurchaseJourneyChecklistItem::isRequired)
            .allMatch(item -> "READY".equalsIgnoreCase(item.getStatus()));
    }

    private void autoAdvanceFromDocuments(PurchaseJourney journey, List<PurchaseJourneyChecklistItem> documents) {
        boolean hasProgress = documents.stream().anyMatch(item -> !"PENDING".equalsIgnoreCase(item.getStatus()));
        boolean allReady = !documents.isEmpty() && documents.stream().allMatch(item -> "READY".equalsIgnoreCase(item.getStatus()));

        if (hasProgress && journey.getStage().ordinal() < PurchaseJourney.PurchaseStage.AGREEMENT.ordinal()) {
            journey.setStage(PurchaseJourney.PurchaseStage.AGREEMENT);
        }
        if (allReady && journey.getStage().ordinal() < PurchaseJourney.PurchaseStage.LEGAL_REVIEW.ordinal()) {
            journey.setStage(PurchaseJourney.PurchaseStage.LEGAL_REVIEW);
        }
    }

    private void autoAdvanceFromLegalTasks(PurchaseJourney journey, List<PurchaseJourneyChecklistItem> legalTasks) {
        boolean hasProgress = legalTasks.stream().anyMatch(item -> !"PENDING".equalsIgnoreCase(item.getStatus()));
        boolean allReady = !legalTasks.isEmpty() && legalTasks.stream().allMatch(item -> "READY".equalsIgnoreCase(item.getStatus()));

        if (hasProgress && journey.getStage().ordinal() < PurchaseJourney.PurchaseStage.LEGAL_REVIEW.ordinal()) {
            journey.setStage(PurchaseJourney.PurchaseStage.LEGAL_REVIEW);
        }
        if (allReady && journey.getStage().ordinal() < PurchaseJourney.PurchaseStage.PAYMENT_PLAN.ordinal()) {
            journey.setStage(PurchaseJourney.PurchaseStage.PAYMENT_PLAN);
        }
    }

    private List<PurchaseJourneyChecklistItem> buildDocumentChecklist(Property property) {
        List<PurchaseJourneyChecklistItem> items = new ArrayList<>();
        items.add(checklistItem("sale_agreement", "Sale agreement draft", "Draft the agreement terms with price, schedule and possession clauses.", "AGENT", true));
        items.add(checklistItem("title_deed", "Title deed / ownership proof", "Collect the title deed or ownership chain documents for legal verification.", "SELLER", true));
        items.add(checklistItem("encumbrance_certificate", "Encumbrance certificate", "Validate there are no active claims or hidden liabilities on the property.", "LAWYER", true));
        items.add(checklistItem("identity_kyc", "Buyer and seller KYC", "Keep Aadhaar, PAN and address proof ready for drafting and registration.", "BUYER", true));
        items.add(checklistItem("tax_receipts", "Property tax receipts", "Confirm the latest tax dues and receipts before registration.", "SELLER", true));
        if (property.getReraNumber() != null && !property.getReraNumber().isBlank()) {
            items.add(checklistItem("rera_compliance", "RERA verification", "Cross-check the listing against the recorded RERA details.", "LAWYER", false));
        }
        if (property.getDharaniPattaNumber() != null && !property.getDharaniPattaNumber().isBlank()) {
            items.add(checklistItem("patta_record", "Patta / land record", "Use the patta reference to confirm the land ownership record.", "LAWYER", false));
        }
        return items;
    }

    private List<PurchaseJourneyChecklistItem> buildLegalChecklist() {
        return List.of(
            checklistItem("title_chain", "Review title chain", "Validate the ownership chain and supporting deed history before agreement.", "LAWYER", true),
            checklistItem("layout_approval", "Verify approvals", "Check layout, building or municipal approvals relevant to the property type.", "LAWYER", true),
            checklistItem("payment_terms", "Lock payment clauses", "Confirm milestone dates, penalty clauses and possession conditions.", "BUYER", true),
            checklistItem("registration_slot", "Prepare registration appointment", "Coordinate the final registration slot and witness readiness.", "AGENT", true)
        );
    }

    private PurchaseJourneyChecklistItem checklistItem(
            String key,
            String label,
            String description,
            String owner,
            boolean required) {
        return PurchaseJourneyChecklistItem.builder()
            .key(key)
            .label(label)
            .description(description)
            .owner(owner)
            .required(required)
            .status("PENDING")
            .build();
    }

    private List<PurchaseJourneyMilestoneItem> buildMilestones(
            BigDecimal agreedPrice,
            LocalDate agreementDate,
            LocalDate registrationDate) {

        BigDecimal quarterAmount = agreedPrice
            .multiply(new BigDecimal("0.25"))
            .setScale(2, RoundingMode.HALF_UP);
        BigDecimal finalAmount = agreedPrice.subtract(quarterAmount.multiply(new BigDecimal("3"))).setScale(2, RoundingMode.HALF_UP);
        LocalDate today = LocalDate.now();

        return List.of(
            milestone("booking_advance", "Booking advance", "Reserve the property and confirm intent with the first 25% payment.", 25, quarterAmount, "Immediately", today.plusDays(2)),
            milestone("agreement_signing", "Agreement signing payment", "Release the next 25% when the agreement draft is approved and signed.", 25, quarterAmount, "At agreement signing", agreementDate),
            milestone("legal_clearance", "Legal clearance payment", "Pay the third 25% once legal checks and sale deed prep are cleared.", 25, quarterAmount, "After legal clearance", agreementDate.plusDays(10)),
            milestone("registration_release", "Registration day release", "Complete the final 25% when the registration appointment closes successfully.", 25, finalAmount, "On registration day", registrationDate)
        );
    }

    private PurchaseJourneyMilestoneItem milestone(
            String key,
            String label,
            String description,
            Integer percentage,
            BigDecimal amount,
            String dueLabel,
            LocalDate dueDate) {
        return PurchaseJourneyMilestoneItem.builder()
            .key(key)
            .label(label)
            .description(description)
            .percentage(percentage)
            .amount(amount)
            .dueLabel(dueLabel)
            .dueDate(dueDate)
            .status("PENDING")
            .reminderCount(0)
            .build();
    }

    private List<PurchaseJourneyChecklistItem> readChecklist(String json) {
        if (json == null || json.isBlank()) {
            return new ArrayList<>();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<PurchaseJourneyChecklistItem>>() {});
        } catch (JsonProcessingException ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to read checklist data");
        }
    }

    private List<PurchaseJourneyMilestoneItem> readMilestones(String json) {
        if (json == null || json.isBlank()) {
            return new ArrayList<>();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<PurchaseJourneyMilestoneItem>>() {});
        } catch (JsonProcessingException ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to read milestone data");
        }
    }

    private String writeValue(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to save purchase journey data");
        }
    }

    private PurchaseJourneyResponse toResponse(PurchaseJourney journey) {
        List<PurchaseJourneyMilestoneItem> milestones = readMilestones(journey.getMilestonesJson());
        milestones.sort(Comparator.comparing(PurchaseJourneyMilestoneItem::getPercentage));
        return PurchaseJourneyResponse.builder()
            .id(journey.getId())
            .propertyId(journey.getPropertyId())
            .propertyTitle(journey.getPropertyTitle())
            .propertyAddress(journey.getPropertyAddress())
            .buyerId(journey.getBuyerId())
            .buyerName(journey.getBuyerName())
            .buyerMobile(journey.getBuyerMobile())
            .agentId(journey.getAgentId())
            .agentName(journey.getAgentName())
            .agentMobile(journey.getAgentMobile())
            .enquiryId(journey.getEnquiryId())
            .stage(journey.getStage().name())
            .status(journey.getStatus().name())
            .listingPrice(journey.getListingPrice())
            .agreedPrice(journey.getAgreedPrice())
            .totalPaid(journey.getTotalPaid())
            .nextAction(journey.getNextAction())
            .notificationsEnabled(journey.isNotificationsEnabled())
            .agreementTargetDate(journey.getAgreementTargetDate())
            .registrationTargetDate(journey.getRegistrationTargetDate())
            .completedAt(journey.getCompletedAt())
            .createdAt(journey.getCreatedAt())
            .updatedAt(journey.getUpdatedAt())
            .documents(readChecklist(journey.getDocumentsJson()))
            .legalTasks(readChecklist(journey.getLegalTasksJson()))
            .milestones(milestones)
            .build();
    }

    private Optional<UserSnapshot> resolveUserSnapshot(String userId) {
        List<UserSnapshot> matches = jdbcTemplate.query("""
            SELECT id,
                   COALESCE(name, '') AS name,
                   COALESCE(mobile, '') AS mobile,
                   COALESCE(fcm_token, '') AS fcm_token,
                   COALESCE(role, '') AS role
            FROM users
            WHERE id = ?
        """, (rs, rowNum) -> new UserSnapshot(
            rs.getString("id"),
            rs.getString("name"),
            rs.getString("mobile"),
            rs.getString("fcm_token"),
            rs.getString("role")
        ), userId);

        return matches.stream().findFirst();
    }

    private String joinAddress(String area, String mandal, String district) {
        return List.of(area, mandal, district).stream()
            .filter(value -> value != null && !value.isBlank())
            .reduce((left, right) -> left + ", " + right)
            .orElse("");
    }

    private String firstNonBlank(String preferred, String fallback) {
        if (preferred != null && !preferred.isBlank()) {
            return preferred.trim();
        }
        return fallback;
    }

    private record UserSnapshot(
        String id,
        String name,
        String mobile,
        String fcmToken,
        String role
    ) {}
}
