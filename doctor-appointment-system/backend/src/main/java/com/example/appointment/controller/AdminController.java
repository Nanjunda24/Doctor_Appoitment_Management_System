package com.example.appointment.controller;

import com.example.appointment.dto.AppointmentDtos.AdminStats;
import com.example.appointment.dto.AppointmentDtos.AppointmentResponse;
import com.example.appointment.dto.AuthDtos.UserResponse;
import com.example.appointment.dto.DoctorDtos.CreateDoctorRequest;
import com.example.appointment.dto.DoctorDtos.DoctorResponse;
import com.example.appointment.dto.PageResponse;
import com.example.appointment.service.AdminService;
import com.example.appointment.service.BookingService;
import com.example.appointment.service.DoctorService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Everything under /api/admin/** requires the ADMIN role (see SecurityConfig). */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final DoctorService doctorService;
    private final BookingService bookingService;
    private final AdminService adminService;

    public AdminController(DoctorService doctorService, BookingService bookingService, AdminService adminService) {
        this.doctorService = doctorService;
        this.bookingService = bookingService;
        this.adminService = adminService;
    }

    @PostMapping("/doctors")
    @ResponseStatus(HttpStatus.CREATED)
    public DoctorResponse createDoctor(@Valid @RequestBody CreateDoctorRequest request) {
        return doctorService.create(request);
    }

    @GetMapping("/users")
    public PageResponse<UserResponse> users(@RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "10") int size) {
        return adminService.users(page, size);
    }

    @GetMapping("/appointments")
    public PageResponse<AppointmentResponse> appointments(@RequestParam(defaultValue = "0") int page,
                                                          @RequestParam(defaultValue = "10") int size) {
        return bookingService.all(page, size);
    }

    @PatchMapping("/appointments/{id}/cancel")
    public AppointmentResponse cancel(@PathVariable Long id) {
        return bookingService.cancelAsAdmin(id);
    }

    @GetMapping("/stats")
    public AdminStats stats() {
        return bookingService.stats();
    }
}
