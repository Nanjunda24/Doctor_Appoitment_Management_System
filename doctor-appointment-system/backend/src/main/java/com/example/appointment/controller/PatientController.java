package com.example.appointment.controller;

import com.example.appointment.dto.AppointmentDtos.AppointmentResponse;
import com.example.appointment.dto.AppointmentDtos.BookingRequest;
import com.example.appointment.dto.PageResponse;
import com.example.appointment.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Everything under /api/patient/** requires the PATIENT role (see SecurityConfig). */
@RestController
@RequestMapping("/api/patient")
public class PatientController {

    private final BookingService bookingService;

    public PatientController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping("/appointments")
    @ResponseStatus(HttpStatus.CREATED)
    public AppointmentResponse book(Authentication auth, @Valid @RequestBody BookingRequest request) {
        return bookingService.book(auth.getName(), request);
    }

    @GetMapping("/appointments")
    public PageResponse<AppointmentResponse> myAppointments(Authentication auth,
                                                            @RequestParam(defaultValue = "0") int page,
                                                            @RequestParam(defaultValue = "10") int size) {
        return bookingService.forPatient(auth.getName(), page, size);
    }

    @PatchMapping("/appointments/{id}/cancel")
    public AppointmentResponse cancel(Authentication auth, @PathVariable Long id) {
        return bookingService.cancelAsPatient(auth.getName(), id);
    }
}
