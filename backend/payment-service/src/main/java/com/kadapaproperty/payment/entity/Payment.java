package com.kadapaproperty.payment.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity @Table(name = "payment")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Payment {

    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false) private String userId;
    private String propertyId;

    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private PaymentType type;

    @Column(nullable = false) private BigDecimal amount;
    private BigDecimal gstAmount;
    private BigDecimal totalAmount;

    private String razorpayOrderId;
    private String razorpayPaymentId;
    private String razorpaySignature;

    @Enumerated(EnumType.STRING)
    private PaymentStatus status = PaymentStatus.PENDING;

    private LocalDateTime validUntil;   // for featured/subscription
    private String planName;            // SILVER | GOLD | PLATINUM
    private String description;
    private String failureReason;

    @CreationTimestamp private LocalDateTime createdAt;
    private LocalDateTime paidAt;

    public enum PaymentType { FEATURED_LISTING, AGENT_SUBSCRIPTION, VALUATION_REPORT }
    public enum PaymentStatus { PENDING, SUCCESS, FAILED, REFUNDED }
}
