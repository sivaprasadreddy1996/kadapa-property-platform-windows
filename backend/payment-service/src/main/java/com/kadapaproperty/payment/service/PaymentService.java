package com.kadapaproperty.payment.service;

import com.kadapaproperty.payment.dto.*;
import com.kadapaproperty.payment.entity.Payment;
import com.kadapaproperty.payment.repository.PaymentRepository;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

@Service @RequiredArgsConstructor @Slf4j
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${razorpay.key-id}") private String razorpayKeyId;
    @Value("${razorpay.secret}") private String razorpaySecret;

    // ── Subscription Plans ─────────────────────────────────────────────────
    private static final Map<String, BigDecimal> PLAN_PRICES = Map.of(
        "SILVER",   new BigDecimal("499"),
        "GOLD",     new BigDecimal("999"),
        "PLATINUM", new BigDecimal("1999")
    );

    private static final int FEATURED_DAYS = 30;
    private static final BigDecimal FEATURED_PRICE = new BigDecimal("999");
    private static final BigDecimal GST_RATE = new BigDecimal("0.18");

    /** Step 1: Create Razorpay order and return order_id to frontend */
    @Transactional
    public CreateOrderResponse createOrder(CreateOrderRequest req, String userId) throws RazorpayException {
        BigDecimal baseAmount = resolveAmount(req);
        BigDecimal gst = baseAmount.multiply(GST_RATE).setScale(2, java.math.RoundingMode.HALF_UP);
        BigDecimal total = baseAmount.add(gst);

        RazorpayClient client = new RazorpayClient(razorpayKeyId, razorpaySecret);
        JSONObject options = new JSONObject();
        options.put("amount", total.multiply(new BigDecimal("100")).intValue()); // paise
        options.put("currency", "INR");
        options.put("receipt", "kp_" + System.currentTimeMillis());
        options.put("notes", new JSONObject()
            .put("userId", userId)
            .put("type", req.getType())
            .put("propertyId", req.getPropertyId() != null ? req.getPropertyId() : "")
        );

        Order rzpOrder = client.orders.create(options);
        String rzpOrderId = rzpOrder.get("id");

        Payment payment = paymentRepository.save(Payment.builder()
            .userId(userId)
            .propertyId(req.getPropertyId())
            .type(Payment.PaymentType.valueOf(req.getType()))
            .amount(baseAmount)
            .gstAmount(gst)
            .totalAmount(total)
            .razorpayOrderId(rzpOrderId)
            .planName(req.getPlanName())
            .description(req.getDescription())
            .status(Payment.PaymentStatus.PENDING)
            .build());

        return CreateOrderResponse.builder()
            .paymentId(payment.getId())
            .razorpayOrderId(rzpOrderId)
            .razorpayKeyId(razorpayKeyId)
            .amount(total)
            .currency("INR")
            .build();
    }

    /** Step 2: Verify Razorpay webhook signature and activate feature */
    @Transactional
    public Payment verifyAndActivate(VerifyPaymentRequest req) {
        // Verify HMAC-SHA256 signature
        String expectedSig = hmacSha256(req.getRazorpayOrderId() + "|" + req.getRazorpayPaymentId(), razorpaySecret);
        if (!expectedSig.equals(req.getRazorpaySignature())) {
            throw new RuntimeException("Payment signature verification failed");
        }

        Payment payment = paymentRepository.findByRazorpayOrderId(req.getRazorpayOrderId())
            .orElseThrow(() -> new RuntimeException("Payment not found"));

        payment.setRazorpayPaymentId(req.getRazorpayPaymentId());
        payment.setRazorpaySignature(req.getRazorpaySignature());
        payment.setStatus(Payment.PaymentStatus.SUCCESS);
        payment.setPaidAt(LocalDateTime.now());

        // Set validity period
        if (payment.getType() == Payment.PaymentType.FEATURED_LISTING) {
            payment.setValidUntil(LocalDateTime.now().plusDays(FEATURED_DAYS));
            kafkaTemplate.send("payment.featured", payment.getId(), Map.of(
                "propertyId", payment.getPropertyId(),
                "validUntil", payment.getValidUntil().toString()
            ));
        } else if (payment.getType() == Payment.PaymentType.AGENT_SUBSCRIPTION) {
            payment.setValidUntil(LocalDateTime.now().plusMonths(1));
            kafkaTemplate.send("payment.subscription", payment.getId(), Map.of(
                "userId",   payment.getUserId(),
                "plan",     payment.getPlanName(),
                "validUntil", payment.getValidUntil().toString()
            ));
        }

        Payment saved = paymentRepository.save(payment);
        kafkaTemplate.send("payment.success", saved.getId(), Map.of(
            "paymentId", saved.getId(), "userId", saved.getUserId(),
            "type", saved.getType().name(), "amount", saved.getTotalAmount()
        ));

        log.info("Payment verified: {} type: {}", saved.getId(), saved.getType());
        return saved;
    }

    public List<Payment> getUserPayments(String userId) {
        return paymentRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public boolean hasActiveSubscription(String userId) {
        return paymentRepository.existsByUserIdAndTypeAndStatusAndValidUntilAfter(
            userId, Payment.PaymentType.AGENT_SUBSCRIPTION,
            Payment.PaymentStatus.SUCCESS, LocalDateTime.now());
    }

    private BigDecimal resolveAmount(CreateOrderRequest req) {
        return switch (req.getType()) {
            case "FEATURED_LISTING"  -> FEATURED_PRICE;
            case "AGENT_SUBSCRIPTION" -> PLAN_PRICES.getOrDefault(req.getPlanName(), new BigDecimal("499"));
            case "VALUATION_REPORT"  -> new BigDecimal("299");
            default -> throw new RuntimeException("Unknown payment type: " + req.getType());
        };
    }

    private String hmacSha256(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes()));
        } catch (Exception e) {
            throw new RuntimeException("HMAC computation failed", e);
        }
    }
}
