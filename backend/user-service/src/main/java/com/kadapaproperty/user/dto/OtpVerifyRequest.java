package com.kadapaproperty.user.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class OtpVerifyRequest {
    @NotBlank private String mobile;
    @NotBlank private String otp;
    private String role;   // BUYER | SELLER | AGENT — only needed for new registration
    private String name;
}
