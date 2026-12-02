package com.example.appointment.controller;

import com.example.appointment.dto.AuthDtos.AuthResponse;
import com.example.appointment.dto.AuthDtos.EmailRequest;
import com.example.appointment.dto.AuthDtos.LoginRequest;
import com.example.appointment.dto.AuthDtos.PasswordResetOtpResponse;
import com.example.appointment.dto.AuthDtos.RegistrationOtpResponse;
import com.example.appointment.dto.AuthDtos.RegisterRequest;
import com.example.appointment.dto.AuthDtos.ResetPasswordRequest;
import com.example.appointment.dto.AuthDtos.UserResponse;
import com.example.appointment.dto.AuthDtos.VerifyRegistrationRequest;
import com.example.appointment.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public RegistrationOtpResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.registerPatient(request);
    }

    @PostMapping("/register/verify-otp")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse verifyRegistration(@Valid @RequestBody VerifyRegistrationRequest request) {
        return authService.verifyRegistration(request);
    }

    @PostMapping("/register/resend-otp")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public RegistrationOtpResponse resendRegistrationOtp(@Valid @RequestBody EmailRequest request) {
        return authService.resendRegistrationOtp(request);
    }

    @PostMapping("/forgot-password")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public PasswordResetOtpResponse requestPasswordReset(@Valid @RequestBody EmailRequest request) {
        return authService.requestPasswordReset(request);
    }

    @PostMapping("/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public UserResponse me(Authentication authentication) {
        return authService.me(authentication.getName());
    }
}
