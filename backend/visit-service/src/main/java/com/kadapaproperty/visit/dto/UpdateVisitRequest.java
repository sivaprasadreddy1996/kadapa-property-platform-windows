package com.kadapaproperty.visit.dto;
import lombok.Data;

@Data public class UpdateVisitRequest {
    private String status; // CONFIRMED|COMPLETED|CANCELLED|NO_SHOW
    private String notes;
}
