package com.kadapaproperty.alert.dto;

import lombok.Data;

import java.util.Map;

@Data
public class CreateAlertRequest {
    private String name;
    private Map<String, Object> filters;
}
