package com.example.appointment.service;

import com.example.appointment.dto.AppointmentDtos.AppointmentResponse;
import com.example.appointment.dto.AuthDtos.UserResponse;
import com.example.appointment.dto.DoctorDtos.DoctorResponse;
import com.example.appointment.dto.SlotDtos.SlotResponse;
import com.example.appointment.entity.Appointment;
import com.example.appointment.entity.Doctor;
import com.example.appointment.entity.TimeSlot;
import com.example.appointment.entity.User;

/**
 * Entity to DTO conversion in one place, so entities never leak to the API
 * (and password hashes never end up in a response).
 */
final class Mapper {

    private Mapper() {
    }

    static DoctorResponse toDto(Doctor d) {
        return new DoctorResponse(d.getId(), d.getUser().getName(), d.getUser().getEmail(),
                d.getSpecialty(), d.getExperienceYears(), d.getBio());
    }

    static SlotResponse toDto(TimeSlot s) {
        Doctor d = s.getDoctor();
        return new SlotResponse(s.getId(), d.getId(), d.getUser().getName(), d.getSpecialty(),
                s.getStartTime(), s.getEndTime(), s.getStatus());
    }

    static AppointmentResponse toDto(Appointment a) {
        TimeSlot s = a.getSlot();
        Doctor d = s.getDoctor();
        User p = a.getPatient();
        return new AppointmentResponse(a.getId(), s.getId(),
                d.getId(), d.getUser().getName(), d.getSpecialty(),
                p.getId(), p.getName(), p.getEmail(),
                s.getStartTime(), s.getEndTime(),
                a.getStatus(), a.getReason(), a.getCreatedAt());
    }

    static UserResponse toDto(User u) {
        return new UserResponse(u.getId(), u.getName(), u.getEmail(), u.getRole());
    }
}
