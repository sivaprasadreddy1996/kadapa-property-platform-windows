package com.kadapaproperty.property.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseJourneyChecklistItem {
    private String key;
    private String label;
    private String description;
    private String owner;
    private boolean required;
    private String status;
    private String note;
    private LocalDateTime updatedAt;
}
