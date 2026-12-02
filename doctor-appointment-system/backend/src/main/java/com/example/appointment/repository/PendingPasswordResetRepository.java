package com.example.appointment.repository;

import com.example.appointment.entity.PendingPasswordReset;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface PendingPasswordResetRepository extends JpaRepository<PendingPasswordReset, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select passwordReset from PendingPasswordReset passwordReset where passwordReset.email = :email")
    Optional<PendingPasswordReset> findByEmailForUpdate(@Param("email") String email);

    void deleteByExpiresAtBefore(LocalDateTime expiresAt);
}
