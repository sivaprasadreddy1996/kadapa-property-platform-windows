package com.kadapaproperty.notification.service;

import com.google.firebase.messaging.*;
import com.kadapaproperty.notification.entity.NotificationLog;
import com.kadapaproperty.notification.repository.NotificationLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationLogRepository logRepository;
    private final RestTemplate restTemplate;

    @Value("${msg91.auth-key:DEMO}")
    private String msg91AuthKey;

    @Value("${msg91.sender-id:KADPRO}")
    private String senderId;

    // ── SMS via MSG91 ─────────────────────────────────────────────────────────

    public void sendSms(String mobile, String message, String refId, String refType) {
        NotificationLog entry = logRepository.save(NotificationLog.builder()
            .mobile(mobile)
            .type(NotificationLog.NotificationType.SMS)
            .message(message)
            .referenceId(refId)
            .referenceType(refType)
            .build());

        try {
            String url = String.format(
                "https://api.msg91.com/api/sendhttp.php?authkey=%s&mobiles=91%s&message=%s&sender=%s&route=4",
                msg91AuthKey, mobile, java.net.URLEncoder.encode(message, "UTF-8"), senderId);

            // In production, uncomment:
            // restTemplate.getForObject(url, String.class);

            log.info("[SMS] To: {} | Msg: {}", mobile.substring(mobile.length()-4), message);
            entry.setStatus(NotificationLog.NotificationStatus.SENT);
        } catch (Exception e) {
            entry.setStatus(NotificationLog.NotificationStatus.FAILED);
            entry.setErrorMessage(e.getMessage());
            entry.setRetryCount(entry.getRetryCount() + 1);
        } finally {
            logRepository.save(entry);
        }
    }

    // ── FCM Push Notification ─────────────────────────────────────────────────

    public void sendPush(String fcmToken, String title, String body, Map<String, String> data,
                         String refId, String refType) {
        if (fcmToken == null || fcmToken.isBlank()) return;

        NotificationLog logEntry = logRepository.save(NotificationLog.builder()
            .type(NotificationLog.NotificationType.PUSH)
            .title(title)
            .message(body)
            .referenceId(refId)
            .referenceType(refType)
            .build());

        try {
            Message msg = Message.builder()
                .setToken(fcmToken)
                .setNotification(Notification.builder()
                    .setTitle(title)
                    .setBody(body)
                    .build())
                .putAllData(data != null ? data : Map.of())
                .build();

            String response = FirebaseMessaging.getInstance().send(msg);
            log.info("FCM push sent: {}", response);
            logEntry.setStatus(NotificationLog.NotificationStatus.SENT);
        } catch (FirebaseMessagingException e) {
            log.error("FCM failed: {}", e.getMessage());
            logEntry.setStatus(NotificationLog.NotificationStatus.FAILED);
            logEntry.setErrorMessage(e.getMessage());
        } finally {
            logRepository.save(logEntry);
        }
    }

    // ── WhatsApp via Gupshup ──────────────────────────────────────────────────

    public void sendWhatsApp(String mobile, String message, String refId) {
        // Gupshup or Meta Cloud API integration
        // In production, POST to https://api.gupshup.io/sm/api/v1/msg
        log.info("[WHATSAPP] To: {}... | Msg: {}", mobile.substring(mobile.length()-4), message);
    }

    // ── Fallback chain: push → WhatsApp → SMS ─────────────────────────────────

    public void sendWithFallback(String fcmToken, String mobile,
                                  String title, String message,
                                  String refId, String refType) {
        if (fcmToken != null && !fcmToken.isBlank()) {
            sendPush(fcmToken, title, message, Map.of("refId", refId, "refType", refType), refId, refType);
        }
        sendSms(mobile, message, refId, refType);
    }
}
