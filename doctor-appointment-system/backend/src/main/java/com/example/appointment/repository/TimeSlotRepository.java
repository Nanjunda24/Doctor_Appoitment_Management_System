package com.example.appointment.repository;

import com.example.appointment.entity.SlotStatus;
import com.example.appointment.entity.TimeSlot;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface TimeSlotRepository extends JpaRepository<TimeSlot, Long> {

    /**
     * Loads the slot with a row-level write lock (SELECT ... FOR UPDATE).
     * Concurrent bookers queue up on this row, so only one can see the slot as AVAILABLE.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from TimeSlot s where s.id = :id")
    Optional<TimeSlot> findByIdForUpdate(@Param("id") Long id);

    Page<TimeSlot> findByDoctorIdAndStatusAndStartTimeAfter(Long doctorId,
                                                            SlotStatus status,
                                                            LocalDateTime after,
                                                            Pageable pageable);

    Page<TimeSlot> findByDoctorId(Long doctorId, Pageable pageable);

    /**
     * True if the doctor already has a slot overlapping [start, end).
     */
    boolean existsByDoctorIdAndStartTimeLessThanAndEndTimeGreaterThan(Long doctorId,
                                                                      LocalDateTime end,
                                                                      LocalDateTime start);

    long countByStatus(SlotStatus status);
}
