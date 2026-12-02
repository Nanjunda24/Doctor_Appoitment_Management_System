package com.example.appointment.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class DoctorDtos {

    private DoctorDtos() {
    }

    /** Admin-only: creates the login account and the doctor profile together. */
    public record CreateDoctorRequest(
            @NotBlank(message = "Name is required")
            @Size(max = 100, message = "Name must be at most 100 characters")
            String name,

            @NotBlank(message = "Email is required")
            @Email(message = "Email must be valid")
            String email,

            @NotBlank(message = "Password is required")
            @Size(min = 8, max = 100, message = "Password must be 8 to 100 characters")
            String password,

            @NotBlank(message = "Specialty is required")
            @Size(max = 100, message = "Specialty must be at most 100 characters")
            String specialty,

            @Min(value = 0, message = "Experience cannot be negative")
            @Max(value = 70, message = "Experience looks too high")
            Integer experienceYears,

            @Size(max = 1000, message = "Bio must be at most 1000 characters")
            String bio) {
    }

    public record DoctorResponse(Long id, String name, String email, String specialty,
                                 Integer experienceYears, String bio) {
    }
}
