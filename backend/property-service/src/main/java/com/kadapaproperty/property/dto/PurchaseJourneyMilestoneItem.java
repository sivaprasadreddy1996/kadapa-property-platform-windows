package com.kadapaproperty.property.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseJourneyMilestoneItem {
    private String key;
    private String label;
    private String description;
    private String status;
    private Integer percentage;
    private BigDecimal amount;
    private String dueLabel;
    private LocalDate dueDate;
    private String note;
    private Integer reminderCount;
    private LocalDateTime lastReminderAt;
    private LocalDateTime paidAt;
    private LocalDateTime updatedAt;
}
