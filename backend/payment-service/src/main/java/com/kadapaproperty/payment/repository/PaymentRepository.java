package com.kadapaproperty.payment.repository;

import com.kadapaproperty.payment.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, String> {
    List<Payment> findByUserIdOrderByCreatedAtDesc(String userId);
    Optional<Payment> findByRazorpayOrderId(String razorpayOrderId);
    boolean existsByUserIdAndTypeAndStatusAndValidUntilAfter(
        String userId, Payment.PaymentType type, Payment.PaymentStatus status, LocalDateTime now);
    Optional<Payment> findByPropertyIdAndTypeAndStatusAndValidUntilAfter(
        String propertyId, Payment.PaymentType type, Payment.PaymentStatus status, LocalDateTime now);
}
