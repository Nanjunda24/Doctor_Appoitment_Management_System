package com.example.appointment.controller;

import com.example.appointment.dto.AppointmentDtos.AppointmentResponse;
import com.example.appointment.dto.PageResponse;
import com.example.appointment.dto.SlotDtos.BulkSlotRequest;
import com.example.appointment.dto.SlotDtos.CreateSlotRequest;
import com.example.appointment.dto.SlotDtos.SlotResponse;
import com.example.appointment.service.BookingService;
import com.example.appointment.service.SlotService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Everything under /api/doctor/** requires the DOCTOR role (see SecurityConfig). */
@RestController
@RequestMapping("/api/doctor")
public class DoctorPortalController {

    private final SlotService slotService;
    private final BookingService bookingService;

    public DoctorPortalController(SlotService slotService, BookingService bookingService) {
        this.slotService = slotService;
        this.bookingService = bookingService;
    }

    @GetMapping("/slots")
    public PageResponse<SlotResponse> mySlots(Authentication auth,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "10") int size) {
        return slotService.mySlots(auth.getName(), page, size);
    }

    @PostMapping("/slots")
    @ResponseStatus(HttpStatus.CREATED)
    public SlotResponse createSlot(Authentication auth, @Valid @RequestBody CreateSlotRequest request) {
        return slotService.create(auth.getName(), request);
    }

    @PostMapping("/slots/bulk")
    @ResponseStatus(HttpStatus.CREATED)
    public List<SlotResponse> createBulk(Authentication auth, @Valid @RequestBody BulkSlotRequest request) {
        return slotService.createBulk(auth.getName(), request);
    }

    @DeleteMapping("/slots/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSlot(Authentication auth, @PathVariable Long id) {
        slotService.delete(auth.getName(), id);
    }

    @GetMapping("/appointments")
    public PageResponse<AppointmentResponse> appointments(Authentication auth,
                                                          @RequestParam(defaultValue = "0") int page,
                                                          @RequestParam(defaultValue = "10") int size) {
        return bookingService.forDoctor(auth.getName(), page, size);
    }
}
