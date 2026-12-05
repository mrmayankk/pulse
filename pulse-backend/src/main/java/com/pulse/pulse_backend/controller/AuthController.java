package com.pulse.pulse_backend.controller;

import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final Map<String, String> otpStore = new HashMap<>();

    @PostMapping("/otp/request")
    public Map<String, String> requestOtp(@RequestBody Map<String, String> request) {
        String phone = request.get("phone");
        String otp = "123456"; // Development-only mock OTP

        otpStore.put(phone, otp);

        return Map.of(
            "message", "OTP generated successfully",
            "dev_otp", otp
        );
    }

    @PostMapping("/otp/verify")
    public Map<String, String> verifyOtp(@RequestBody Map<String, String> request) {
        String phone = request.get("phone");
        String otp = request.get("code");

        if (otp != null && otp.equals(otpStore.get(phone))) {
            return Map.of("message", "Login successful", "phone", phone);
        }

        throw new RuntimeException("Invalid OTP");
    }
}