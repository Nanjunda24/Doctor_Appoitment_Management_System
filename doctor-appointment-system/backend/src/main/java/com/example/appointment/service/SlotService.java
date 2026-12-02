package com.example.appointment.service;

import com.example.appointment.dto.PageResponse;
import com.example.appointment.dto.SlotDtos.BulkSlotRequest;
import com.example.appointment.dto.SlotDtos.CreateSlotRequest;
import com.example.appointment.dto.SlotDtos.SlotResponse;
import com.example.appointment.entity.Doctor;
import com.example.appointment.entity.SlotStatus;
import com.example.appointment.entity.TimeSlot;
import com.example.appointment.exception.BadRequestException;
import com.example.appointment.exception.ConflictException;
import com.example.appointment.exception.ResourceNotFoundException;
import com.example.appointment.repository.DoctorRepository;
import com.example.appointment.repository.TimeSlotRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class SlotService {

    private static final int MAX_BULK_SLOTS = 48;

    private final TimeSlotRepository slotRepository;
    private final DoctorRepository doctorRepository;

    public SlotService(TimeSlotRepository slotRepository, DoctorRepository doctorRepository) {
        this.slotRepository = slotRepository;
        this.doctorRepository = doctorRepository;
    }

    /** Public: future, still-available slots for one doctor, soonest first. */
    @Transactional(readOnly = true)
    public PageResponse<SlotResponse> availableForDoctor(Long doctorId, int page, int size) {
        if (!doctorRepository.existsById(doctorId)) {
            throw new ResourceNotFoundException("Doctor " + doctorId + " not found");
        }
        Pageable pageable = PageRequest.of(Math.max(page, 0), DoctorService.clampSize(size),
                Sort.by("startTime"));
        return PageResponse.from(slotRepository
                .findByDoctorIdAndStatusAndStartTimeAfter(doctorId, SlotStatus.AVAILABLE,
                        LocalDateTime.now(), pageable)
                .map(Mapper::toDto));
    }

    /** Doctor: all of my own slots (available and booked), soonest first. */
    @Transactional(readOnly = true)
    public PageResponse<SlotResponse> mySlots(String doctorEmail, int page, int size) {
        Doctor doctor = doctorOf(doctorEmail);
        Pageable pageable = PageRequest.of(Math.max(page, 0), DoctorService.clampSize(size),
                Sort.by(Sort.Direction.DESC, "startTime"));
        return PageResponse.from(slotRepository.findByDoctorId(doctor.getId(), pageable).map(Mapper::toDto));
    }

    @Transactional
    public SlotResponse create(String doctorEmail, CreateSlotRequest req) {
        Doctor doctor = doctorOf(doctorEmail);
        return Mapper.toDto(saveSlot(doctor, req.startTime(), req.endTime()));
    }

    /** Splits [fromTime, toTime) on one date into equal slots and publishes them all or none. */
    @Transactional
    public List<SlotResponse> createBulk(String doctorEmail, BulkSlotRequest req) {
        Doctor doctor = doctorOf(doctorEmail);
        LocalDateTime cursor = req.date().atTime(req.fromTime());
        LocalDateTime windowEnd = req.date().atTime(req.toTime());
        if (!windowEnd.isAfter(cursor)) {
            throw new BadRequestException("'To' time must be after 'from' time.");
        }

        List<SlotResponse> created = new ArrayList<>();
        while (!cursor.plusMinutes(req.slotMinutes()).isAfter(windowEnd)) {
            if (created.size() >= MAX_BULK_SLOTS) {
                throw new BadRequestException("Too many slots at once (max " + MAX_BULK_SLOTS + ").");
            }
            LocalDateTime end = cursor.plusMinutes(req.slotMinutes());
            created.add(Mapper.toDto(saveSlot(doctor, cursor, end)));
            cursor = end;
        }
        if (created.isEmpty()) {
            throw new BadRequestException("The time window is shorter than one slot.");
        }
        return created;
    }

    /** A doctor can withdraw only their own slots, and only while nobody has booked them. */
    @Transactional
    public void delete(String doctorEmail, Long slotId) {
        Doctor doctor = doctorOf(doctorEmail);
        TimeSlot slot = slotRepository.findByIdForUpdate(slotId)
                .orElseThrow(() -> new ResourceNotFoundException("Slot " + slotId + " not found"));
        if (!slot.getDoctor().getId().equals(doctor.getId())) {
            throw new AccessDeniedException("Not your slot");
        }
        if (slot.getStatus() == SlotStatus.BOOKED) {
            throw new ConflictException("This slot is booked. Ask the admin to cancel the appointment first.");
        }
        slotRepository.delete(slot);
    }

    private TimeSlot saveSlot(Doctor doctor, LocalDateTime start, LocalDateTime end) {
        if (!end.isAfter(start)) {
            throw new BadRequestException("End time must be after start time.");
        }
        if (!start.isAfter(LocalDateTime.now())) {
            throw new BadRequestException("Slots must start in the future.");
        }
        if (slotRepository.existsByDoctorIdAndStartTimeLessThanAndEndTimeGreaterThan(doctor.getId(), end, start)) {
            throw new ConflictException("You already have a slot overlapping " + start + " - " + end + ".");
        }
        return slotRepository.save(new TimeSlot(doctor, start, end));
    }

    private Doctor doctorOf(String email) {
        return doctorRepository.findByUserEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found for " + email));
    }
}
