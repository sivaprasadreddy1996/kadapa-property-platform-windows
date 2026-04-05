package com.kadapaproperty.notification.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kadapaproperty.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class EventConsumer {

    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "enquiry.created", groupId = "notification-service")
    public void onEnquiryCreated(String payload) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> event = objectMapper.readValue(payload, Map.class);

            String agentMobile = (String) event.get("agentMobile");
            String agentFcmToken = (String) event.get("agentFcmToken");
            String buyerName = (String) event.getOrDefault("buyerName", "A buyer");
            String propertyTitle = (String) event.getOrDefault("propertyTitle", "your listing");
            String propertyId = (String) event.get("propertyId");
            String enquiryId = (String) event.get("enquiryId");

            String message = String.format(
                "%s is interested in '%s'. Login to Kadapa Property to respond. ID: %s",
                buyerName, propertyTitle, enquiryId);

            if (agentMobile != null) {
                notificationService.sendWithFallback(
                    agentFcmToken, agentMobile,
                    "New Enquiry Received!", message,
                    enquiryId, "ENQUIRY");
            }
        } catch (Exception e) {
            log.error("Error processing enquiry.created event: {}", e.getMessage());
        }
    }

    @KafkaListener(topics = "price.dropped", groupId = "notification-service")
    public void onPriceDropped(String payload) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> event = objectMapper.readValue(payload, Map.class);
            String propertyId = (String) event.get("propertyId");
            String propertyTitle = (String) event.getOrDefault("title", "A property");
            Object newPrice = event.get("price");

            // In production: query wishlist service for users who saved this property
            // and send them alerts
            log.info("Price drop event for property: {} new price: {}", propertyId, newPrice);
        } catch (Exception e) {
            log.error("Error processing price.dropped: {}", e.getMessage());
        }
    }

    @KafkaListener(topics = "property.created", groupId = "notification-service")
    public void onPropertyCreated(String payload) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> event = objectMapper.readValue(payload, Map.class);
            String propertyId = (String) event.get("propertyId");
            String mandal = (String) event.get("mandal");
            String type = (String) event.get("type");

            // In production: query alert-service for buyers who have saved searches
            // matching this mandal/type/price and notify them
            log.info("New property in {} type {} - checking saved search alerts", mandal, type);
        } catch (Exception e) {
            log.error("Error processing property.created: {}", e.getMessage());
        }
    }

    @KafkaListener(topics = "visit.scheduled", groupId = "notification-service")
    public void onVisitScheduled(String payload) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> event = objectMapper.readValue(payload, Map.class);
            String buyerMobile = (String) event.get("buyerMobile");
            String agentMobile = (String) event.get("agentMobile");
            String scheduledAt = (String) event.getOrDefault("scheduledAt", "soon");
            String propertyAddress = (String) event.getOrDefault("propertyAddress", "the property");
            String visitId = (String) event.get("visitId");

            if (buyerMobile != null) {
                notificationService.sendSms(buyerMobile,
                    String.format("Site visit confirmed at %s on %s. Agent will meet you there.", propertyAddress, scheduledAt),
                    visitId, "VISIT");
            }
            if (agentMobile != null) {
                notificationService.sendSms(agentMobile,
                    String.format("Visit scheduled at %s on %s. Buyer will be there.", propertyAddress, scheduledAt),
                    visitId, "VISIT");
            }
        } catch (Exception e) {
            log.error("Error processing visit.scheduled: {}", e.getMessage());
        }
    }

    @KafkaListener(topics = "purchase.journey.started", groupId = "notification-service")
    public void onPurchaseJourneyStarted(String payload) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> event = objectMapper.readValue(payload, Map.class);
            String buyerMobile = (String) event.get("buyerMobile");
            String buyerFcmToken = (String) event.get("buyerFcmToken");
            String agentMobile = (String) event.get("agentMobile");
            String agentFcmToken = (String) event.get("agentFcmToken");
            String propertyTitle = (String) event.getOrDefault("propertyTitle", "the property");
            String buyerName = (String) event.getOrDefault("buyerName", "Buyer");
            String journeyId = (String) event.get("journeyId");

            String buyerMessage = String.format(
                "Your purchase workflow for '%s' is now active. Complete agreement, legal checks and 25%% milestones from one place.",
                propertyTitle
            );
            String agentMessage = String.format(
                "%s is ready to move ahead on '%s'. Guide them through agreement, legal review and registration.",
                buyerName,
                propertyTitle
            );

            if (buyerMobile != null && !buyerMobile.isBlank()) {
                notificationService.sendWithFallback(
                    buyerFcmToken,
                    buyerMobile,
                    "Purchase Journey Started",
                    buyerMessage,
                    journeyId,
                    "PURCHASE_JOURNEY"
                );
            }
            if (agentMobile != null && !agentMobile.isBlank()) {
                notificationService.sendWithFallback(
                    agentFcmToken,
                    agentMobile,
                    "Buyer Ready To Proceed",
                    agentMessage,
                    journeyId,
                    "PURCHASE_JOURNEY"
                );
            }
        } catch (Exception e) {
            log.error("Error processing purchase.journey.started: {}", e.getMessage());
        }
    }

    @KafkaListener(topics = "purchase.milestone.reminder", groupId = "notification-service")
    public void onPurchaseMilestoneReminder(String payload) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> event = objectMapper.readValue(payload, Map.class);
            String buyerMobile = (String) event.get("buyerMobile");
            String buyerFcmToken = (String) event.get("buyerFcmToken");
            String milestoneLabel = (String) event.getOrDefault("milestoneLabel", "next milestone");
            String propertyTitle = (String) event.getOrDefault("propertyTitle", "your property");
            String journeyId = (String) event.get("journeyId");
            String dueLabel = (String) event.getOrDefault("dueLabel", "soon");
            Object amount = event.get("milestoneAmount");

            if (buyerMobile != null && !buyerMobile.isBlank()) {
                notificationService.sendWithFallback(
                    buyerFcmToken,
                    buyerMobile,
                    "Next Payment Reminder",
                    String.format(
                        "%s for '%s' is due %s. Planned amount: Rs. %s.",
                        milestoneLabel,
                        propertyTitle,
                        dueLabel,
                        amount != null ? amount : ""
                    ),
                    journeyId,
                    "PURCHASE_PAYMENT"
                );
            }
        } catch (Exception e) {
            log.error("Error processing purchase.milestone.reminder: {}", e.getMessage());
        }
    }

    @KafkaListener(topics = "purchase.completed", groupId = "notification-service")
    public void onPurchaseCompleted(String payload) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> event = objectMapper.readValue(payload, Map.class);
            String buyerMobile = (String) event.get("buyerMobile");
            String agentMobile = (String) event.get("agentMobile");
            String propertyTitle = (String) event.getOrDefault("propertyTitle", "the property");
            String journeyId = (String) event.get("journeyId");

            if (buyerMobile != null && !buyerMobile.isBlank()) {
                notificationService.sendSms(
                    buyerMobile,
                    String.format("Registration flow completed for '%s'. Keep agreement, payment and deed copies safely archived.", propertyTitle),
                    journeyId,
                    "PURCHASE_JOURNEY"
                );
            }
            if (agentMobile != null && !agentMobile.isBlank()) {
                notificationService.sendSms(
                    agentMobile,
                    String.format("Purchase workflow completed for '%s'. Registration and final closure have been recorded.", propertyTitle),
                    journeyId,
                    "PURCHASE_JOURNEY"
                );
            }
        } catch (Exception e) {
            log.error("Error processing purchase.completed: {}", e.getMessage());
        }
    }
}
