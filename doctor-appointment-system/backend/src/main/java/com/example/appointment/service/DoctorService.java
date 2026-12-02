package com.example.appointment.service;

import com.example.appointment.dto.DoctorDtos.CreateDoctorRequest;
import com.example.appointment.dto.DoctorDtos.DoctorResponse;
import com.example.appointment.dto.PageResponse;
import com.example.appointment.entity.Doctor;
import com.example.appointment.entity.Role;
import com.example.appointment.entity.User;
import com.example.appointment.exception.ConflictException;
import com.example.appointment.exception.ResourceNotFoundException;
import com.example.appointment.repository.DoctorRepository;
import com.example.appointment.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DoctorService {

    static final int MAX_PAGE_SIZE = 50;

    private final DoctorRepository doctorRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DoctorService(DoctorRepository doctorRepository,
                         UserRepository userRepository,
                         PasswordEncoder passwordEncoder) {
        this.doctorRepository = doctorRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public PageResponse<DoctorResponse> search(String specialty, String name, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), clampSize(size), Sort.by("user.name"));
        Page<Doctor> result = doctorRepository.search(blankToEmpty(specialty), blankToEmpty(name), pageable);
        return PageResponse.from(result.map(Mapper::toDto));
    }

    @Transactional(readOnly = true)
    public DoctorResponse get(Long id) {
        return Mapper.toDto(find(id));
    }

    @Transactional(readOnly = true)
    public List<String> specialties() {
        return doctorRepository.findDistinctSpecialties();
    }

    /** Admin only: creates the doctor's login and profile atomically. */
    @Transactional
    public DoctorResponse create(CreateDoctorRequest req) {
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("An account with this email already exists.");
        }
        User user = userRepository.save(new User(req.name().trim(), email,
                passwordEncoder.encode(req.password()), Role.DOCTOR));
        Doctor doctor = doctorRepository.save(new Doctor(user, req.specialty().trim(),
                req.experienceYears(), req.bio()));
        return Mapper.toDto(doctor);
    }

    Doctor find(Long id) {
        return doctorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor " + id + " not found"));
    }

    static int clampSize(int size) {
        if (size < 1) {
            return 10;
        }
        return Math.min(size, MAX_PAGE_SIZE);
    }

    private static String blankToEmpty(String s) {
        return s == null ? "" : s.trim();
    }
}
