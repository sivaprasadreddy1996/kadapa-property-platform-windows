package com.kadapaproperty.visit.dto;
import lombok.Data;
@Data public class FeedbackRequest {
    private String feedback;
    private Integer rating; // 1-5
}
