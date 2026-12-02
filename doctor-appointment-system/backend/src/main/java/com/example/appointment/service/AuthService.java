package com.example.appointment.service;

import com.example.appointment.dto.AuthDtos.AuthResponse;
import com.example.appointment.dto.AuthDtos.EmailRequest;
import com.example.appointment.dto.AuthDtos.LoginRequest;
import com.example.appointment.dto.AuthDtos.PasswordResetOtpResponse;
import com.example.appointment.dto.AuthDtos.RegistrationOtpResponse;
import com.example.appointment.dto.AuthDtos.RegisterRequest;
import com.example.appointment.dto.AuthDtos.ResetPasswordRequest;
import com.example.appointment.dto.AuthDtos.UserResponse;
import com.example.appointment.dto.AuthDtos.VerifyRegistrationRequest;
import com.example.appointment.entity.PendingPasswordReset;
import com.example.appointment.entity.PendingRegistration;
import com.example.appointment.entity.Role;
import com.example.appointment.entity.User;
import com.example.appointment.exception.BadRequestException;
import com.example.appointment.exception.ConflictException;
import com.example.appointment.exception.EmailDeliveryException;
import com.example.appointment.exception.ResourceNotFoundException;
import com.example.appointment.repository.PendingRegistrationRepository;
import com.example.appointment.repository.PendingPasswordResetRepository;
import com.example.appointment.repository.UserRepository;
import com.example.appointment.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Locale;

@Service
public class AuthService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Duration OTP_LIFETIME = Duration.ofMinutes(10);
    private static final Duration OTP_RESEND_DELAY = Duration.ofSeconds(60);
    private static final int MAX_OTP_ATTEMPTS = 5;
    private static final String PASSWORD_RESET_NOTICE =
            "If an account exists for this email, a password reset code has been sent.";
    private static final String PASSWORD_RESET_CODE_ERROR =
            "The reset code is incorrect or expired. Request a new code.";

    private final UserRepository userRepository;
    private final PendingRegistrationRepository pendingRegistrationRepository;
    private final PendingPasswordResetRepository pendingPasswordResetRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final JavaMailSender mailSender;
    private final String mailFrom;

    public AuthService(UserRepository userRepository,
                       PendingRegistrationRepository pendingRegistrationRepository,
                       PendingPasswordResetRepository pendingPasswordResetRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtService jwtService,
                       JavaMailSender mailSender,
                       @Value("${app.mail.from}") String mailFrom) {
        this.userRepository = userRepository;
        this.pendingRegistrationRepository = pendingRegistrationRepository;
        this.pendingPasswordResetRepository = pendingPasswordResetRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.mailSender = mailSender;
        this.mailFrom = mailFrom;
    }

    /** Public sign-up always creates a PATIENT. Doctors are onboarded by an admin. */
    @Transactional
    public RegistrationOtpResponse registerPatient(RegisterRequest req) {
        String email = normalizeEmail(req.email());
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("An account with this email already exists.");
        }

        LocalDateTime now = LocalDateTime.now();
        pendingRegistrationRepository.deleteByExpiresAtBefore(now);
        PendingRegistration pending = pendingRegistrationRepository.findByEmailForUpdate(email).orElse(null);
        if (pending != null && pending.getLastSentAt().plus(OTP_RESEND_DELAY).isAfter(now)) {
            throw new ConflictException("Please wait before requesting another verification code.");
        }

        String otp = generateOtp();
        if (pending == null) {
            pending = new PendingRegistration(email, req.name().trim(),
                    passwordEncoder.encode(req.password()), passwordEncoder.encode(otp),
                    now.plus(OTP_LIFETIME), now, 0);
        } else {
            pending.setName(req.name().trim());
            pending.setPasswordHash(passwordEncoder.encode(req.password()));
            pending.setOtpHash(passwordEncoder.encode(otp));
            pending.setExpiresAt(now.plus(OTP_LIFETIME));
            pending.setLastSentAt(now);
            pending.setFailedAttempts(0);
        }
        pendingRegistrationRepository.save(pending);
        sendRegistrationOtp(email, otp);
        return otpResponse(email);
    }

    @Transactional(noRollbackFor = BadRequestException.class)
    public AuthResponse verifyRegistration(VerifyRegistrationRequest request) {
        String email = normalizeEmail(request.email());
        PendingRegistration pending = pendingRegistrationRepository.findByEmailForUpdate(email)
                .orElseThrow(() -> new BadRequestException("No pending registration was found. Please sign up again."));
        LocalDateTime now = LocalDateTime.now();
        if (!pending.getExpiresAt().isAfter(now)) {
            pendingRegistrationRepository.delete(pending);
            throw new BadRequestException("The verification code has expired. Please sign up again.");
        }
        if (pending.getFailedAttempts() >= MAX_OTP_ATTEMPTS) {
            pendingRegistrationRepository.delete(pending);
            throw new BadRequestException("Too many incorrect codes. Please sign up again.");
        }
        if (!passwordEncoder.matches(request.otp(), pending.getOtpHash())) {
            int failedAttempts = pending.getFailedAttempts() + 1;
            pending.setFailedAttempts(failedAttempts);
            if (failedAttempts >= MAX_OTP_ATTEMPTS) {
                pendingRegistrationRepository.delete(pending);
                throw new BadRequestException("Too many incorrect codes. Please sign up again.");
            }
            throw new BadRequestException("The verification code is incorrect.");
        }
        if (userRepository.existsByEmail(email)) {
            pendingRegistrationRepository.delete(pending);
            throw new ConflictException("An account with this email already exists.");
        }

        User user = userRepository.save(new User(pending.getName(), email,
                pending.getPasswordHash(), Role.PATIENT));
        pendingRegistrationRepository.delete(pending);
        return toAuthResponse(user);
    }

    @Transactional(noRollbackFor = BadRequestException.class)
    public RegistrationOtpResponse resendRegistrationOtp(EmailRequest request) {
        String email = normalizeEmail(request.email());
        PendingRegistration pending = pendingRegistrationRepository.findByEmailForUpdate(email)
                .orElseThrow(() -> new BadRequestException("No pending registration was found. Please sign up again."));
        LocalDateTime now = LocalDateTime.now();
        if (!pending.getExpiresAt().isAfter(now)) {
            pendingRegistrationRepository.delete(pending);
            throw new BadRequestException("Your registration has expired. Please sign up again.");
        }
        if (pending.getLastSentAt().plus(OTP_RESEND_DELAY).isAfter(now)) {
            throw new ConflictException("Please wait before requesting another verification code.");
        }

        String otp = generateOtp();
        pending.setOtpHash(passwordEncoder.encode(otp));
        pending.setExpiresAt(now.plus(OTP_LIFETIME));
        pending.setLastSentAt(now);
        pending.setFailedAttempts(0);
        pendingRegistrationRepository.save(pending);
        sendRegistrationOtp(email, otp);
        return otpResponse(email);
    }

    @Transactional
    public PasswordResetOtpResponse requestPasswordReset(EmailRequest request) {
        String email = normalizeEmail(request.email());
        LocalDateTime now = LocalDateTime.now();
        pendingPasswordResetRepository.deleteByExpiresAtBefore(now);
        if (userRepository.findByEmail(email).isEmpty()) {
            return passwordResetOtpResponse(email);
        }

        PendingPasswordReset pending = pendingPasswordResetRepository.findByEmailForUpdate(email).orElse(null);
        if (pending != null && pending.getLastSentAt().plus(OTP_RESEND_DELAY).isAfter(now)) {
            return passwordResetOtpResponse(email);
        }

        String otp = generateOtp();
        if (pending == null) {
            pending = new PendingPasswordReset(email, passwordEncoder.encode(otp),
                    now.plus(OTP_LIFETIME), now, 0);
        } else {
            pending.setOtpHash(passwordEncoder.encode(otp));
            pending.setExpiresAt(now.plus(OTP_LIFETIME));
            pending.setLastSentAt(now);
            pending.setFailedAttempts(0);
        }
        pendingPasswordResetRepository.save(pending);
        sendPasswordResetOtp(email, otp);
        return passwordResetOtpResponse(email);
    }

    @Transactional(noRollbackFor = BadRequestException.class)
    public void resetPassword(ResetPasswordRequest request) {
        String email = normalizeEmail(request.email());
        PendingPasswordReset pending = pendingPasswordResetRepository.findByEmailForUpdate(email)
                .orElseThrow(() -> new BadRequestException(PASSWORD_RESET_CODE_ERROR));
        LocalDateTime now = LocalDateTime.now();
        if (!pending.getExpiresAt().isAfter(now)) {
            pendingPasswordResetRepository.delete(pending);
            throw new BadRequestException(PASSWORD_RESET_CODE_ERROR);
        }
        if (pending.getFailedAttempts() >= MAX_OTP_ATTEMPTS) {
            pendingPasswordResetRepository.delete(pending);
            throw new BadRequestException("Too many incorrect codes. Request a new password reset code.");
        }
        if (!passwordEncoder.matches(request.otp(), pending.getOtpHash())) {
            int failedAttempts = pending.getFailedAttempts() + 1;
            pending.setFailedAttempts(failedAttempts);
            if (failedAttempts >= MAX_OTP_ATTEMPTS) {
                pendingPasswordResetRepository.delete(pending);
                throw new BadRequestException("Too many incorrect codes. Request a new password reset code.");
            }
            throw new BadRequestException(PASSWORD_RESET_CODE_ERROR);
        }

        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            pendingPasswordResetRepository.delete(pending);
            throw new BadRequestException(PASSWORD_RESET_CODE_ERROR);
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        pendingPasswordResetRepository.delete(pending);
    }

    @Scheduled(fixedDelay = 60_000)
    @Transactional
    public void deleteExpiredRegistrations() {
        LocalDateTime now = LocalDateTime.now();
        pendingRegistrationRepository.deleteByExpiresAtBefore(now);
        pendingPasswordResetRepository.deleteByExpiresAtBefore(now);
    }

    public AuthResponse login(LoginRequest req) {
        String email = req.email().trim().toLowerCase();
        // throws BadCredentialsException on a wrong password; the global handler turns it into 401
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, req.password()));
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return toAuthResponse(user);
    }

    @Transactional(readOnly = true)
    public UserResponse me(String email) {
        return Mapper.toDto(userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found")));
    }

    private AuthResponse toAuthResponse(User user) {
        return new AuthResponse(jwtService.generateToken(user), user.getId(), user.getName(),
                user.getEmail(), user.getRole());
    }

    private void sendRegistrationOtp(String email, String otp) {
        sendOtpEmail(email, "Your CareSlot verification code",
                "Your verification code is " + otp + ". It expires in 10 minutes."
                        + " If you did not request this, you can ignore this email.");
    }

    private void sendPasswordResetOtp(String email, String otp) {
        sendOtpEmail(email, "Reset your CareSlot password",
                "Your password reset code is " + otp + ". It expires in 10 minutes."
                        + " If you did not request this, you can ignore this email.");
    }

    private void sendOtpEmail(String email, String subject, String text) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailFrom);
        message.setTo(email);
        message.setSubject(subject);
        message.setText(text);
        try {
            mailSender.send(message);
        } catch (MailException ex) {
            throw new EmailDeliveryException(ex);
        }
    }

    private RegistrationOtpResponse otpResponse(String email) {
        return new RegistrationOtpResponse("A verification code has been sent to your email.",
                email, OTP_LIFETIME.toSeconds(), OTP_RESEND_DELAY.toSeconds());
    }

    private PasswordResetOtpResponse passwordResetOtpResponse(String email) {
        return new PasswordResetOtpResponse(PASSWORD_RESET_NOTICE,
                email, OTP_LIFETIME.toSeconds(), OTP_RESEND_DELAY.toSeconds());
    }

    private String generateOtp() {
        return String.format(Locale.ROOT, "%06d", SECURE_RANDOM.nextInt(1_000_000));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
