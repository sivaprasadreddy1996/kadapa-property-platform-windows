package com.kadapaproperty.user.dto;

import lombok.Builder;
import lombok.Data;

@Data @Builder
public class AuthResponse {
    private String accessToken;
    private String refreshToken;
    private String userId;
    private String role;
    private boolean isNewUser;
}
