package com.example.appointment.dto;

import com.example.appointment.entity.SlotStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public final class SlotDtos {

    private SlotDtos() {
    }

    public record CreateSlotRequest(
            @NotNull(message = "Start time is required") LocalDateTime startTime,
            @NotNull(message = "End time is required") LocalDateTime endTime) {
    }

    /** Publish a whole day at once, e.g. 09:00 to 13:00 in 30 minute slots. */
    public record BulkSlotRequest(
            @NotNull(message = "Date is required") LocalDate date,
            @NotNull(message = "From time is required") LocalTime fromTime,
            @NotNull(message = "To time is required") LocalTime toTime,
            @NotNull(message = "Slot length is required")
            @Min(value = 10, message = "Slots must be at least 10 minutes")
            @Max(value = 240, message = "Slots must be at most 240 minutes")
            Integer slotMinutes) {
    }

    public record SlotResponse(Long id, Long doctorId, String doctorName, String specialty,
                               LocalDateTime startTime, LocalDateTime endTime, SlotStatus status) {
    }
}
