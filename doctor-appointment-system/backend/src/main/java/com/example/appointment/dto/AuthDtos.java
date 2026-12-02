package com.example.appointment.dto;

import com.example.appointment.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank(message = "Name is required")
            @Size(max = 100, message = "Name must be at most 100 characters")
            String name,

            @NotBlank(message = "Email is required")
            @Email(message = "Email must be valid")
            String email,

            @NotBlank(message = "Password is required")
            @Size(min = 8, max = 100, message = "Password must be 8 to 100 characters")
            String password) {
    }

    public record VerifyRegistrationRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Email must be valid")
            String email,

            @NotBlank(message = "Verification code is required")
            @Pattern(regexp = "\\d{6}", message = "Verification code must be 6 digits")
            String otp) {
    }

    public record EmailRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Email must be valid")
            String email) {
    }

    public record ResetPasswordRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Email must be valid")
            String email,

            @NotBlank(message = "Verification code is required")
            @Pattern(regexp = "\\d{6}", message = "Verification code must be 6 digits")
            String otp,

            @NotBlank(message = "New password is required")
            @Size(min = 8, max = 100, message = "Password must be 8 to 100 characters")
            String newPassword) {
    }

    public record RegistrationOtpResponse(
            String message,
            String email,
            long expiresInSeconds,
            long resendAfterSeconds) {
    }

    public record PasswordResetOtpResponse(
            String message,
            String email,
            long expiresInSeconds,
            long resendAfterSeconds) {
    }

    public record LoginRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Email must be valid")
            String email,

            @NotBlank(message = "Password is required")
            String password) {
    }

    public record AuthResponse(String token, Long id, String name, String email, Role role) {
    }

    public record UserResponse(Long id, String name, String email, Role role) {
    }
}
