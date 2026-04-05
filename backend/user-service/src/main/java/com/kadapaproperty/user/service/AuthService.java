package com.kadapaproperty.user.service;

import com.kadapaproperty.user.dto.*;
import com.kadapaproperty.user.entity.User;
import com.kadapaproperty.user.repository.UserRepository;
import com.kadapaproperty.user.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final OtpService otpService;
    private final JwtService jwtService;

    public String sendOtp(OtpRequest request) {
        validateMobile(request.getMobile());
        return otpService.sendOtp(request.getMobile());
    }

    @Transactional
    public AuthResponse verifyOtp(OtpVerifyRequest request) {
        if (!otpService.verifyOtp(request.getMobile(), request.getOtp())) {
            throw new RuntimeException("Invalid or expired OTP");
        }

        User user = userRepository.findByMobile(request.getMobile())
            .orElseGet(() -> registerNewUser(request));

        if (!user.isActive()) {
            throw new RuntimeException("Your account has been suspended. Contact support.");
        }

        String accessToken = jwtService.generateAccessToken(user.getId(), user.getRole().name());
        String refreshToken = jwtService.generateRefreshToken(user.getId());

        return AuthResponse.builder()
            .accessToken(accessToken)
            .refreshToken(refreshToken)
            .userId(user.getId())
            .role(user.getRole().name())
            .isNewUser(request.getRole() != null)
            .build();
    }

    private User registerNewUser(OtpVerifyRequest request) {
        User.UserRole role = request.getRole() != null
            ? User.UserRole.valueOf(request.getRole().toUpperCase())
            : User.UserRole.BUYER;

        return userRepository.save(User.builder()
            .mobile(request.getMobile())
            .role(role)
            .name(request.getName())
            .preferredLanguage(User.Language.ENGLISH)
            .build());
    }

    private void validateMobile(String mobile) {
        if (!mobile.matches("^[6-9]\\d{9}$")) {
            throw new RuntimeException("Invalid Indian mobile number");
        }
    }
}
