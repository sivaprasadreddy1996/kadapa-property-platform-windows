package com.kadapaproperty.enquiry.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CreateEnquiryRequest {
    @NotBlank private String propertyId;
    private String agentId;
    private String buyerName;
    private String buyerMobile;
    private String propertyTitle;
    private String propertyAddress;
    private String message;
    private String sourcePage;
    private String intentType;
}
