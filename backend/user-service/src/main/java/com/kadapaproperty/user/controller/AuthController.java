package com.kadapaproperty.user.controller;

import com.kadapaproperty.user.dto.*;
import com.kadapaproperty.user.entity.User;
import com.kadapaproperty.user.repository.UserRepository;
import com.kadapaproperty.user.security.JwtService;
import com.kadapaproperty.user.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final UserRepository userRepository;
    private final JwtService jwtService;

    @PostMapping("/otp/send")
    public ResponseEntity<?> sendOtp(@Valid @RequestBody OtpRequest request) {
        String devOtp = authService.sendOtp(request);
        if (devOtp != null) {
            return ResponseEntity.ok(Map.of(
                "message", "OTP sent successfully",
                "devOtp", devOtp
            ));
        }
        return ResponseEntity.ok(Map.of("message", "OTP sent successfully"));
    }

    @PostMapping("/otp/verify")
    public ResponseEntity<AuthResponse> verifyOtp(@Valid @RequestBody OtpVerifyRequest request) {
        return ResponseEntity.ok(authService.verifyOtp(request));
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refreshToken(@RequestBody Map<String, String> body) {
        String refreshToken = body.get("refreshToken");
        if (!jwtService.isTokenValid(refreshToken)) {
            return ResponseEntity.status(401).body(Map.of("error", "Invalid refresh token"));
        }
        String userId = jwtService.extractUserId(refreshToken);
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("User not found"));
        String newAccess = jwtService.generateAccessToken(userId, user.getRole().name());
        return ResponseEntity.ok(Map.of("accessToken", newAccess));
    }

    @GetMapping("/me")
    public ResponseEntity<?> getMe(@RequestHeader("Authorization") String authHeader) {
        String token = authHeader.replace("Bearer ", "");
        String userId = jwtService.extractUserId(token);
        return ResponseEntity.ok(userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("User not found")));
    }

    @PutMapping("/fcm-token")
    public ResponseEntity<?> updateFcmToken(@RequestHeader("Authorization") String authHeader,
                                             @RequestBody Map<String, String> body) {
        String userId = jwtService.extractUserId(authHeader.replace("Bearer ", ""));
        userRepository.findById(userId).ifPresent(u -> {
            u.setFcmToken(body.get("fcmToken"));
            userRepository.save(u);
        });
        return ResponseEntity.ok(Map.of("message", "FCM token updated"));
    }
}
