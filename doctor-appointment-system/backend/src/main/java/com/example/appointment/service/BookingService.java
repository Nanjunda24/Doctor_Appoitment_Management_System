package com.example.appointment.service;

import com.example.appointment.dto.AppointmentDtos.AdminStats;
import com.example.appointment.dto.AppointmentDtos.AppointmentResponse;
import com.example.appointment.dto.AppointmentDtos.BookingRequest;
import com.example.appointment.dto.PageResponse;
import com.example.appointment.entity.Appointment;
import com.example.appointment.entity.AppointmentStatus;
import com.example.appointment.entity.Doctor;
import com.example.appointment.entity.Role;
import com.example.appointment.entity.SlotStatus;
import com.example.appointment.entity.TimeSlot;
import com.example.appointment.entity.User;
import com.example.appointment.exception.BadRequestException;
import com.example.appointment.exception.ConflictException;
import com.example.appointment.exception.ResourceNotFoundException;
import com.example.appointment.exception.SlotUnavailableException;
import com.example.appointment.repository.AppointmentRepository;
import com.example.appointment.repository.DoctorRepository;
import com.example.appointment.repository.TimeSlotRepository;
import com.example.appointment.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * The heart of the system: booking and cancelling without ever double booking a slot.
 *
 * How double booking is prevented (defence in depth):
 *  1. @Transactional makes "check slot is free + mark it booked + insert appointment" one atomic unit.
 *  2. The slot row is read with SELECT ... FOR UPDATE (PESSIMISTIC_WRITE). A second request for the same
 *     slot blocks on that row until the first commits, then sees status BOOKED and is rejected with 409.
 *  3. TimeSlot has a @Version column. If anything ever bypasses the lock, the stale update fails with an
 *     optimistic-lock error, which the global handler also reports as 409.
 */
@Service
public class BookingService {

    private final TimeSlotRepository slotRepository;
    private final AppointmentRepository appointmentRepository;
    private final UserRepository userRepository;
    private final DoctorRepository doctorRepository;

    public BookingService(TimeSlotRepository slotRepository,
                          AppointmentRepository appointmentRepository,
                          UserRepository userRepository,
                          DoctorRepository doctorRepository) {
        this.slotRepository = slotRepository;
        this.appointmentRepository = appointmentRepository;
        this.userRepository = userRepository;
        this.doctorRepository = doctorRepository;
    }

    @Transactional
    public AppointmentResponse book(String patientEmail, BookingRequest req) {
        User patient = userRepository.findByEmail(patientEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        TimeSlot slot = slotRepository.findByIdForUpdate(req.slotId())
                .orElseThrow(() -> new ResourceNotFoundException("Slot " + req.slotId() + " not found"));

        if (!slot.getStartTime().isAfter(LocalDateTime.now())) {
            throw new BadRequestException("This slot has already started or passed.");
        }
        if (slot.getStatus() != SlotStatus.AVAILABLE) {
            throw new SlotUnavailableException(slot.getId());
        }

        slot.setStatus(SlotStatus.BOOKED);
        slotRepository.save(slot);
        Appointment appointment = appointmentRepository.save(new Appointment(patient, slot, req.reason()));
        return Mapper.toDto(appointment);
    }

    /** A patient cancels one of their own appointments; the slot becomes bookable again. */
    @Transactional
    public AppointmentResponse cancelAsPatient(String patientEmail, Long appointmentId) {
        Appointment appointment = findAppointment(appointmentId);
        if (!appointment.getPatient().getEmail().equals(patientEmail)) {
            throw new AccessDeniedException("Not your appointment");
        }
        return cancel(appointment);
    }

    /** An admin can cancel any appointment. */
    @Transactional
    public AppointmentResponse cancelAsAdmin(Long appointmentId) {
        return cancel(findAppointment(appointmentId));
    }

    @Transactional(readOnly = true)
    public PageResponse<AppointmentResponse> forPatient(String patientEmail, int page, int size) {
        User patient = userRepository.findByEmail(patientEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return PageResponse.from(appointmentRepository
                .findByPatientId(patient.getId(), pageable(page, size))
                .map(Mapper::toDto));
    }

    @Transactional(readOnly = true)
    public PageResponse<AppointmentResponse> forDoctor(String doctorEmail, int page, int size) {
        Doctor doctor = doctorRepository.findByUserEmail(doctorEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found"));
        return PageResponse.from(appointmentRepository
                .findBySlotDoctorId(doctor.getId(), pageable(page, size))
                .map(Mapper::toDto));
    }

    @Transactional(readOnly = true)
    public PageResponse<AppointmentResponse> all(int page, int size) {
        return PageResponse.from(appointmentRepository.findAll(pageable(page, size)).map(Mapper::toDto));
    }

    @Transactional(readOnly = true)
    public AdminStats stats() {
        return new AdminStats(
                userRepository.countByRole(Role.PATIENT),
                userRepository.countByRole(Role.DOCTOR),
                slotRepository.countByStatus(SlotStatus.AVAILABLE),
                appointmentRepository.countByStatus(AppointmentStatus.BOOKED),
                appointmentRepository.countByStatus(AppointmentStatus.CANCELLED));
    }

    private AppointmentResponse cancel(Appointment appointment) {
        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new ConflictException("This appointment is already cancelled.");
        }
        // lock the slot so a cancel and a fresh booking of the same slot cannot interleave
        TimeSlot slot = slotRepository.findByIdForUpdate(appointment.getSlot().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Slot not found"));
        if (!slot.getStartTime().isAfter(LocalDateTime.now())) {
            throw new BadRequestException("This appointment has already started and can no longer be cancelled.");
        }
        appointment.setStatus(AppointmentStatus.CANCELLED);
        slot.setStatus(SlotStatus.AVAILABLE);
        slotRepository.save(slot);
        return Mapper.toDto(appointmentRepository.save(appointment));
    }

    private Appointment findAppointment(Long id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment " + id + " not found"));
    }

    private Pageable pageable(int page, int size) {
        return PageRequest.of(Math.max(page, 0), DoctorService.clampSize(size),
                Sort.by(Sort.Direction.DESC, "createdAt"));
    }
}
