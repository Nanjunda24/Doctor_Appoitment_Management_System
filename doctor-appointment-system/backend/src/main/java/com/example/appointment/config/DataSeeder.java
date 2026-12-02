package com.example.appointment.config;

import com.example.appointment.entity.Doctor;
import com.example.appointment.entity.Role;
import com.example.appointment.entity.TimeSlot;
import com.example.appointment.entity.User;
import com.example.appointment.repository.DoctorRepository;
import com.example.appointment.repository.TimeSlotRepository;
import com.example.appointment.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Seeds an admin, a few doctors, a demo patient and some open slots so the app is usable on first run.
 * Disabled during tests (profile "test") so tests control their own data.
 */
@Component
@Profile("!test")
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final DoctorRepository doctorRepository;
    private final TimeSlotRepository slotRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.email}")
    private String adminEmail;

    @Value("${app.admin.password}")
    private String adminPassword;

    public DataSeeder(UserRepository userRepository, DoctorRepository doctorRepository,
                      TimeSlotRepository slotRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.doctorRepository = doctorRepository;
        this.slotRepository = slotRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (userRepository.existsByEmail(adminEmail)) {
            return;
        }
        userRepository.save(new User("Admin", adminEmail, passwordEncoder.encode(adminPassword), Role.ADMIN));
        userRepository.save(new User("Demo Patient", "patient@demo.com",
                passwordEncoder.encode("Patient@123"), Role.PATIENT));

        seedDoctor("Dr. Asha Rao", "asha.rao@clinic.com", "Cardiology", 14,
                "Interventional cardiologist focused on preventive heart care.");
        seedDoctor("Dr. Vikram Mehta", "vikram.mehta@clinic.com", "Dermatology", 9,
                "Treats acne, eczema and hair loss, with a special interest in cosmetic dermatology.");
        seedDoctor("Dr. Neha Kapoor", "neha.kapoor@clinic.com", "Pediatrics", 11,
                "Child health, vaccinations and developmental check-ups.");
        seedDoctor("Dr. Rahul Nair", "rahul.nair@clinic.com", "Orthopedics", 16,
                "Sports injuries, joint replacement and spine care.");
        seedDoctor("Dr. Sana Iqbal", "sana.iqbal@clinic.com", "Cardiology", 7,
                "Echocardiography and heart failure management.");
        seedDoctor("Dr. Arjun Das", "arjun.das@clinic.com", "Neurology", 12,
                "Migraine, epilepsy and stroke recovery.");
    }

    private void seedDoctor(String name, String email, String specialty, int years, String bio) {
        User user = userRepository.save(new User(name, email, passwordEncoder.encode("Doctor@123"), Role.DOCTOR));
        Doctor doctor = doctorRepository.save(new Doctor(user, specialty, years, bio));

        // 30 minute slots, 09:00 to 12:00, for each of the next 5 days
        for (int day = 1; day <= 5; day++) {
            LocalDate date = LocalDate.now().plusDays(day);
            LocalDateTime start = date.atTime(LocalTime.of(9, 0));
            for (int i = 0; i < 6; i++) {
                slotRepository.save(new TimeSlot(doctor, start.plusMinutes(30L * i), start.plusMinutes(30L * (i + 1))));
            }
        }
    }
}
