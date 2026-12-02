package com.example.appointment.dto;

import com.example.appointment.entity.AppointmentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class AppointmentDtos {

    private AppointmentDtos() {
    }

    public record BookingRequest(
            @NotNull(message = "Slot id is required") Long slotId,
            @Size(max = 500, message = "Reason must be at most 500 characters") String reason) {
    }

    public record AppointmentResponse(Long id, Long slotId,
                                      Long doctorId, String doctorName, String specialty,
                                      Long patientId, String patientName, String patientEmail,
                                      LocalDateTime startTime, LocalDateTime endTime,
                                      AppointmentStatus status, String reason, LocalDateTime createdAt) {
    }

    public record AdminStats(long patients, long doctors, long availableSlots,
                             long bookedAppointments, long cancelledAppointments) {
    }
}
