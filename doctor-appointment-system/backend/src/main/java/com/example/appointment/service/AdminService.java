package com.example.appointment.service;

import com.example.appointment.dto.AuthDtos.UserResponse;
import com.example.appointment.dto.PageResponse;
import com.example.appointment.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminService {

    private final UserRepository userRepository;

    public AdminService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> users(int page, int size) {
        return PageResponse.from(userRepository
                .findAll(PageRequest.of(Math.max(page, 0), DoctorService.clampSize(size), Sort.by("id")))
                .map(Mapper::toDto));
    }
}
