package com.kadapaproperty.user.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Random;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class OtpService {

    private final StringRedisTemplate redisTemplate;
    private final RestTemplate restTemplate;

    @Value("${msg91.auth-key:DEMO_KEY}")
    private String msg91AuthKey;

    @Value("${msg91.template-id:DEMO_TEMPLATE}")
    private String templateId;

    @Value("${app.otp.expiry-minutes:10}")
    private int otpExpiryMinutes;

    private static final String OTP_PREFIX = "otp:";
    private static final String OTP_ATTEMPTS_PREFIX = "otp_attempts:";

    public String sendOtp(String mobile) {
        // Rate limit: max 3 OTPs per 15 minutes
        String attemptsKey = OTP_ATTEMPTS_PREFIX + mobile;
        String attempts = redisTemplate.opsForValue().get(attemptsKey);
        if (attempts != null && Integer.parseInt(attempts) >= 3) {
            throw new RuntimeException("Too many OTP requests. Try again in 15 minutes.");
        }

        String otp = generateOtp();
        String redisKey = OTP_PREFIX + mobile;

        redisTemplate.opsForValue().set(redisKey, otp, otpExpiryMinutes, TimeUnit.MINUTES);
        redisTemplate.opsForValue().increment(attemptsKey);
        redisTemplate.expire(attemptsKey, 15, TimeUnit.MINUTES);

        sendViaMSG91(mobile, otp);
        log.info("OTP sent to mobile ending in {}", mobile.substring(mobile.length() - 4));
        return isDevMode() ? otp : null;
    }

    public boolean verifyOtp(String mobile, String otp) {
        String redisKey = OTP_PREFIX + mobile;
        String storedOtp = redisTemplate.opsForValue().get(redisKey);

        if (storedOtp != null && storedOtp.equals(otp)) {
            redisTemplate.delete(redisKey);
            redisTemplate.delete(OTP_ATTEMPTS_PREFIX + mobile);
            return true;
        }
        return false;
    }

    private String generateOtp() {
        return String.format("%06d", new Random().nextInt(999999));
    }

    private void sendViaMSG91(String mobile, String otp) {
        // MSG91 API integration
        // In production replace with actual MSG91 HTTP call
        // String url = "https://api.msg91.com/api/v5/otp?template_id=" + templateId
        //     + "&mobile=91" + mobile + "&authkey=" + msg91AuthKey + "&otp=" + otp;
        // restTemplate.getForObject(url, String.class);
        log.info("[DEV MODE] OTP for {}: {}", mobile, otp); // Remove in production
    }

    private boolean isDevMode() {
        return msg91AuthKey == null || msg91AuthKey.isBlank() || msg91AuthKey.toUpperCase().startsWith("DEMO");
    }
}
