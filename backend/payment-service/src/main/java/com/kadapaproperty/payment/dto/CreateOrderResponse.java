package com.kadapaproperty.payment.dto;
import lombok.*;
import java.math.BigDecimal;

@Data @Builder
public class CreateOrderResponse {
    private String paymentId;
    private String razorpayOrderId;
    private String razorpayKeyId;
    private BigDecimal amount;
    private String currency;
}
