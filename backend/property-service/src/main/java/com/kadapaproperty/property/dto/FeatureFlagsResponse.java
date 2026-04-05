package com.kadapaproperty.property.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FeatureFlagsResponse {
    private boolean purchaseJourneyEnabled;
    private boolean legalChecklistEnabled;
    private boolean registrationWorkflowEnabled;
    private boolean milestonePaymentsEnabled;
}
