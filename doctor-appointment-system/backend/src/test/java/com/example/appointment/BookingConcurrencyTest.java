package com.example.appointment;

import com.example.appointment.dto.AppointmentDtos.BookingRequest;
import com.example.appointment.entity.Doctor;
import com.example.appointment.entity.Role;
import com.example.appointment.entity.SlotStatus;
import com.example.appointment.entity.TimeSlot;
import com.example.appointment.entity.User;
import com.example.appointment.exception.SlotUnavailableException;
import com.example.appointment.repository.AppointmentRepository;
import com.example.appointment.repository.DoctorRepository;
import com.example.appointment.repository.TimeSlotRepository;
import com.example.appointment.repository.UserRepository;
import com.example.appointment.service.BookingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The key business rule: when many patients race for the same slot, exactly one wins.
 */
@SpringBootTest
@ActiveProfiles("test")
class BookingConcurrencyTest {

    private static final int PATIENTS = 10;

    @Autowired BookingService bookingService;
    @Autowired UserRepository userRepository;
    @Autowired DoctorRepository doctorRepository;
    @Autowired TimeSlotRepository slotRepository;
    @Autowired AppointmentRepository appointmentRepository;

    @Test
    void onlyOnePatientCanBookTheSameSlot() throws Exception {
        User doctorUser = userRepository.save(new User("Dr Race", "race.doc@test.com", "x", Role.DOCTOR));
        Doctor doctor = doctorRepository.save(new Doctor(doctorUser, "Cardiology", 5, "test"));
        TimeSlot slot = slotRepository.save(new TimeSlot(doctor,
                LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(1).plusMinutes(30)));

        List<String> patientEmails = new ArrayList<>();
        for (int i = 0; i < PATIENTS; i++) {
            String email = "racer" + i + "@test.com";
            userRepository.save(new User("Racer " + i, email, "x", Role.PATIENT));
            patientEmails.add(email);
        }

        ExecutorService pool = Executors.newFixedThreadPool(PATIENTS);
        CountDownLatch startGun = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();

        for (String email : patientEmails) {
            Callable<Boolean> attempt = () -> {
                startGun.await();
                try {
                    bookingService.book(email, new BookingRequest(slot.getId(), "race"));
                    return true;
                } catch (SlotUnavailableException | org.springframework.orm.ObjectOptimisticLockingFailureException e) {
                    return false;
                }
            };
            results.add(pool.submit(attempt));
        }

        startGun.countDown(); // all threads fire at once
        int successes = 0;
        for (Future<Boolean> f : results) {
            if (f.get(30, TimeUnit.SECONDS)) {
                successes++;
            }
        }
        pool.shutdown();

        assertEquals(1, successes, "exactly one booking must succeed");
        assertEquals(SlotStatus.BOOKED, slotRepository.findById(slot.getId()).orElseThrow().getStatus());
        long booked = appointmentRepository.findAll().stream()
                .filter(a -> a.getSlot().getId().equals(slot.getId())).count();
        assertEquals(1, booked, "exactly one appointment row for the slot");
    }
}
