package com.example.appointment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "pending_password_resets")
public class PendingPasswordReset {

    @Id
    @Column(length = 254)
    private String email;

    @Column(nullable = false, length = 60)
    private String otpHash;

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    @Column(nullable = false)
    private LocalDateTime lastSentAt;

    @Column(nullable = false)
    private int failedAttempts;

    protected PendingPasswordReset() {
    }

    public PendingPasswordReset(String email, String otpHash, LocalDateTime expiresAt,
                                LocalDateTime lastSentAt, int failedAttempts) {
        this.email = email;
        this.otpHash = otpHash;
        this.expiresAt = expiresAt;
        this.lastSentAt = lastSentAt;
        this.failedAttempts = failedAttempts;
    }

    public String getEmail() { return email; }
    public String getOtpHash() { return otpHash; }
    public void setOtpHash(String otpHash) { this.otpHash = otpHash; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }
    public LocalDateTime getLastSentAt() { return lastSentAt; }
    public void setLastSentAt(LocalDateTime lastSentAt) { this.lastSentAt = lastSentAt; }
    public int getFailedAttempts() { return failedAttempts; }
    public void setFailedAttempts(int failedAttempts) { this.failedAttempts = failedAttempts; }
}
