package com.kadapaproperty.visit.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class VisitAvailabilityResponse {
    private String propertyId;
    private String agentId;
    private LocalDateTime windowStart;
    private LocalDateTime windowEnd;
    private List<LocalDateTime> busySlots;
}
