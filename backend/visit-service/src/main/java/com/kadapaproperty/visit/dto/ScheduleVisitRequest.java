package com.kadapaproperty.visit.dto;
import lombok.Data;
import java.time.LocalDateTime;

@Data public class ScheduleVisitRequest {
    private String enquiryId;
    private String propertyId;
    private String agentId;
    private String buyerName;
    private String buyerMobile;
    private String propertyTitle;
    private String propertyAddress;
    private LocalDateTime scheduledAt;
}
