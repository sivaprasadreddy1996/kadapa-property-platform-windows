package com.kadapaproperty.payment.controller;

import com.kadapaproperty.payment.dto.*;
import com.kadapaproperty.payment.entity.Payment;
import com.kadapaproperty.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/order")
    public ResponseEntity<CreateOrderResponse> createOrder(
            @RequestBody CreateOrderRequest req,
            @RequestHeader("X-User-Id") String userId) throws Exception {
        return ResponseEntity.ok(paymentService.createOrder(req, userId));
    }

    @PostMapping("/verify")
    public ResponseEntity<Payment> verify(@RequestBody VerifyPaymentRequest req) {
        return ResponseEntity.ok(paymentService.verifyAndActivate(req));
    }

    @GetMapping("/my")
    public ResponseEntity<List<Payment>> myPayments(@RequestHeader("X-User-Id") String userId) {
        return ResponseEntity.ok(paymentService.getUserPayments(userId));
    }

    @GetMapping("/subscription/active")
    public ResponseEntity<Map<String, Boolean>> hasActiveSubscription(
            @RequestHeader("X-User-Id") String userId) {
        return ResponseEntity.ok(Map.of("active", paymentService.hasActiveSubscription(userId)));
    }

    // Subscription plans info
    @GetMapping("/plans")
    public ResponseEntity<List<Map<String, Object>>> getPlans() {
        return ResponseEntity.ok(List.of(
            Map.of("name","SILVER",   "price",499,  "listings",10,  "features", List.of("10 listings/month","Basic analytics","Email support")),
            Map.of("name","GOLD",     "price",999,  "listings",999, "features", List.of("Unlimited listings","Advanced analytics","Priority support","Featured badge")),
            Map.of("name","PLATINUM", "price",1999, "listings",999, "features", List.of("Everything in Gold","Buyer requirement leads","Dedicated relationship manager","Monthly market report"))
        ));
    }
}
