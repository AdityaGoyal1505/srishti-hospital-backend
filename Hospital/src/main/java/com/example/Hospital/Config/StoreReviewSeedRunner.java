package com.example.Hospital.Config;

import com.example.Hospital.Repository.AppointmentRepository;
import com.example.Hospital.Repository.DoctorRepository;
import com.example.Hospital.Repository.UserRepository;
import com.example.Hospital.Repository.VisitNoteRepository;
import com.example.Hospital.Service.OtpAuthenticationService;
import com.example.Hospital.model.Appointment;
import com.example.Hospital.model.Doctor;
import com.example.Hospital.model.User;
import com.example.Hospital.model.VisitNote;
import com.example.Hospital.model.enums.AppointmentStatus;
import com.example.Hospital.model.enums.AppointmentType;
import com.example.Hospital.model.enums.UserRole;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * One-shot demo patient + appointments for Google Play / App Store review.
 * Run: {@code ./scripts/seed-store-review.sh}
 */
@Component
@ConditionalOnProperty(name = "hospital.store-review.run-seed", havingValue = "true")
public class StoreReviewSeedRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(StoreReviewSeedRunner.class);

    private static final String DEMO_NAME = "Google Play Review";
    private static final String DEMO_EMAIL = "play-review@srishtihospital.in";

    private final ConfigurableApplicationContext context;
    private final UserRepository userRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final VisitNoteRepository visitNoteRepository;
    private final String storeReviewPhone;

    public StoreReviewSeedRunner(
            ConfigurableApplicationContext context,
            UserRepository userRepository,
            DoctorRepository doctorRepository,
            AppointmentRepository appointmentRepository,
            VisitNoteRepository visitNoteRepository,
            @Value("${hospital.auth.store-review-phone:}") String storeReviewPhone) {
        this.context = context;
        this.userRepository = userRepository;
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
        this.visitNoteRepository = visitNoteRepository;
        this.storeReviewPhone = storeReviewPhone == null ? "" : storeReviewPhone.trim();
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            seed();
        } catch (Exception ex) {
            log.error("Store review seed failed", ex);
            exit(1);
        }
        exit(0);
    }

    private void exit(int code) {
        int springCode = SpringApplication.exit(context, () -> code);
        System.exit(springCode);
    }

    @Transactional
    protected void seed() {
        String phone = OtpAuthenticationService.normalizePhone(storeReviewPhone);
        if (phone.isBlank()) {
            throw new IllegalStateException("hospital.auth.store-review-phone is not configured");
        }

        User patient = userRepository.findByPhone(phone).orElseGet(() -> {
            User user = new User();
            user.setName(DEMO_NAME);
            user.setPhone(phone);
            user.setEmail(DEMO_EMAIL);
            user.setRole(UserRole.PATIENT);
            user.setActive(true);
            user.setProfileCompleted(true);
            user.setPasswordHash(null);
            return userRepository.save(user);
        });

        User doctorUser = doctorRepository.findAll().stream()
                .map(Doctor::getUser)
                .filter(u -> u != null && u.isActive() && u.getRole() == UserRole.DOCTOR)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "No active doctor with a linked user account — add a doctor before seeding"));

        List<Appointment> existing = appointmentRepository.findByPatient_IdOrderByCreatedAtDesc(patient.getId());
        if (existing.isEmpty()) {
            Instant now = Instant.now();

            Appointment upcoming = new Appointment();
            upcoming.setPatient(patient);
            upcoming.setDoctor(doctorUser);
            upcoming.setType(AppointmentType.DOCTOR);
            upcoming.setPreferredAt(now.plus(3, ChronoUnit.DAYS));
            upcoming.setStartAt(now.plus(3, ChronoUnit.DAYS));
            upcoming.setEndAt(now.plus(3, ChronoUnit.DAYS).plus(15, ChronoUnit.MINUTES));
            upcoming.setPatientTimeZone("Asia/Kolkata");
            upcoming.setStatus(AppointmentStatus.CONFIRMED);
            upcoming.setReason("Demo follow-up (store review)");
            appointmentRepository.save(upcoming);

            Appointment past = new Appointment();
            past.setPatient(patient);
            past.setDoctor(doctorUser);
            past.setType(AppointmentType.DOCTOR);
            past.setPreferredAt(now.minus(14, ChronoUnit.DAYS));
            past.setStartAt(now.minus(14, ChronoUnit.DAYS));
            past.setEndAt(now.minus(14, ChronoUnit.DAYS).plus(15, ChronoUnit.MINUTES));
            past.setPatientTimeZone("Asia/Kolkata");
            past.setStatus(AppointmentStatus.COMPLETED);
            past.setReason("Demo consultation (store review)");
            appointmentRepository.save(past);

            if (visitNoteRepository.findByPatient_IdOrderByCreatedAtDesc(patient.getId()).isEmpty()) {
                VisitNote note = new VisitNote();
                note.setPatient(patient);
                note.setDoctor(doctorUser);
                note.setAppointment(past);
                note.setNotes("Sample visit summary for app reviewers. Fictional demo data only — not a real clinical record.");
                visitNoteRepository.save(note);
            }
        }

        log.info(
                "Store review account ready: userId={}, phone={}, login OTP=see hospital.auth.store-review-otp",
                patient.getId(),
                phone);
    }
}