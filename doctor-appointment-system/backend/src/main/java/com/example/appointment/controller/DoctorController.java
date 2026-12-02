package com.example.appointment.controller;

import com.example.appointment.dto.DoctorDtos.DoctorResponse;
import com.example.appointment.dto.PageResponse;
import com.example.appointment.dto.SlotDtos.SlotResponse;
import com.example.appointment.service.DoctorService;
import com.example.appointment.service.SlotService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Public, read-only browsing: anyone can search doctors and see their open slots.
 * (Note the plural /api/doctors here versus the doctor-only /api/doctor/** area.)
 */
@RestController
@RequestMapping("/api/doctors")
public class DoctorController {

    private final DoctorService doctorService;
    private final SlotService slotService;

    public DoctorController(DoctorService doctorService, SlotService slotService) {
        this.doctorService = doctorService;
        this.slotService = slotService;
    }

    @GetMapping
    public PageResponse<DoctorResponse> search(@RequestParam(required = false) String specialty,
                                               @RequestParam(required = false) String name,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "9") int size) {
        return doctorService.search(specialty, name, page, size);
    }

    @GetMapping("/specialties")
    public List<String> specialties() {
        return doctorService.specialties();
    }

    @GetMapping("/{id}")
    public DoctorResponse get(@PathVariable Long id) {
        return doctorService.get(id);
    }

    @GetMapping("/{id}/slots")
    public PageResponse<SlotResponse> availableSlots(@PathVariable Long id,
                                                     @RequestParam(defaultValue = "0") int page,
                                                     @RequestParam(defaultValue = "12") int size) {
        return slotService.availableForDoctor(id, page, size);
    }
}
