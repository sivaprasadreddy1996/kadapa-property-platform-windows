package com.kadapaproperty.enquiry.dto;
import lombok.Data;
@Data
public class UpdateStatusRequest {
    private String status; // NEW|CONTACTED|VISIT_SCHEDULED|VISIT_DONE|NEGOTIATING|DEAL_CLOSED|NOT_INTERESTED|LOST
    private String notes;
}
