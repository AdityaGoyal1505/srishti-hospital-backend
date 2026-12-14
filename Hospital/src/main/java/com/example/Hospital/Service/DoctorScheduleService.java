package com.example.Hospital.Service;

import com.example.Hospital.DTO.request.CreateDoctorScheduleRequest;
import com.example.Hospital.DTO.request.UpdateDoctorScheduleRequest;
import com.example.Hospital.DTO.response.DoctorScheduleResponse;
import com.example.Hospital.Repository.AppointmentRepository;
import com.example.Hospital.Repository.DoctorScheduleRepository;
import com.example.Hospital.Repository.UserRepository;
import com.example.Hospital.model.Appointment;
import com.example.Hospital.model.DoctorSchedule;
import com.example.Hospital.model.User;
import com.example.Hospital.model.enums.AppointmentStatus;
import com.example.Hospital.model.enums.NotificationType;
import com.example.Hospital.model.enums.UserRole;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class DoctorScheduleService {

    private static final ZoneId DEFAULT_ZONE = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter DISPLAY_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    private final DoctorScheduleRepository scheduleRepository;
    private final UserRepository userRepository;
    private final AppointmentRepository appointmentRepository;
    private final NotificationHelper notificationHelper;

    public DoctorScheduleService(
            DoctorScheduleRepository scheduleRepository,
            UserRepository userRepository,
            AppointmentRepository appointmentRepository,
            NotificationHelper notificationHelper
    ) {
        this.scheduleRepository = scheduleRepository;
        this.userRepository = userRepository;
        this.appointmentRepository = appointmentRepository;
        this.notificationHelper = notificationHelper;
    }

    @Transactional
    public DoctorScheduleResponse createSchedule(
            CreateDoctorScheduleRequest request
    ) {
        validateDates(
                request.validFrom(),
                request.validUntil(),
                request.blockedDates(),
                request.leaveDates()
        );

        User doctor = userRepository.findById(request.doctorId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Doctor not found"
                ));

        if (doctor.getRole() != UserRole.DOCTOR) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selected user is not a doctor"
            );
        }

        boolean onCall = Boolean.TRUE.equals(request.onCall());

        DoctorSchedule schedule = new DoctorSchedule();
        schedule.setDoctor(doctor);
        schedule.setOnCall(onCall);
        schedule.setDayOfWeek(onCall ? null : request.dayOfWeek());
        schedule.setStartTime(onCall ? null : request.startTime());
        schedule.setEndTime(onCall ? null : request.endTime());
        schedule.setValidFrom(request.validFrom());
        schedule.setValidUntil(request.validUntil());
        schedule.setBlockedDates(
                request.blockedDates() == null
                        ? new HashSet<>()
                        : new HashSet<>(request.blockedDates())
        );
        schedule.setLeaveDates(
                request.leaveDates() == null
                        ? new HashSet<>()
                        : new HashSet<>(request.leaveDates())
        );
        schedule.setActive(true);

        validateNoOverlap(schedule, null);

        DoctorSchedule saved = scheduleRepository.save(schedule);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<DoctorScheduleResponse> getAllSchedules() {
        return scheduleRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public DoctorScheduleResponse getScheduleById(Long id) {
        return toResponse(findSchedule(id));
    }

    @Transactional(readOnly = true)
    public List<DoctorScheduleResponse> getSchedulesByDoctor(
            Long doctorId
    ) {
        if (!userRepository.existsById(doctorId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Doctor not found"
            );
        }

        return scheduleRepository.findByDoctor_IdAndActiveTrue(doctorId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public DoctorScheduleResponse updateSchedule(
            Long id,
            UpdateDoctorScheduleRequest request
    ) {
        DoctorSchedule schedule = findSchedule(id);

        validateDates(
                request.validFrom(),
                request.validUntil(),
                request.blockedDates(),
                request.leaveDates()
        );

        List<Appointment> previouslyCovered = findAppointmentsCoveredBy(schedule);
        boolean onCall = Boolean.TRUE.equals(request.onCall());

        schedule.setOnCall(onCall);
        schedule.setDayOfWeek(onCall ? null : request.dayOfWeek());
        schedule.setStartTime(onCall ? null : request.startTime());
        schedule.setEndTime(onCall ? null : request.endTime());
        schedule.setValidFrom(request.validFrom());
        schedule.setValidUntil(request.validUntil());

        schedule.setBlockedDates(
                request.blockedDates() == null
                        ? new HashSet<>()
                        : new HashSet<>(request.blockedDates())
        );
        schedule.setLeaveDates(
                request.leaveDates() == null
                        ? new HashSet<>()
                        : new HashSet<>(request.leaveDates())
        );

        validateNoOverlap(schedule, id);

        DoctorSchedule saved = scheduleRepository.save(schedule);
        notifyAffectedAppointments(previouslyCovered, saved.getDoctor().getId(), null);
        return toResponse(saved);
    }

    @Transactional
    public DoctorScheduleResponse updateStatus(
            Long id,
            boolean active
    ) {
        DoctorSchedule schedule = findSchedule(id);

        if (active) {
            validateNoOverlap(schedule, id);
            schedule.setActive(true);
            return toResponse(scheduleRepository.save(schedule));
        }

        List<Appointment> previouslyCovered = findAppointmentsCoveredBy(schedule);
        schedule.setActive(false);
        DoctorSchedule saved = scheduleRepository.save(schedule);
        notifyAffectedAppointments(previouslyCovered, saved.getDoctor().getId(), null);
        return toResponse(saved);
    }

    @Transactional
    public void deleteSchedule(Long id) {
        DoctorSchedule schedule = findSchedule(id);
        List<Appointment> previouslyCovered = findAppointmentsCoveredBy(schedule);
        Long doctorId = schedule.getDoctor().getId();
        scheduleRepository.delete(schedule);
        notifyAffectedAppointments(previouslyCovered, doctorId, id);
    }

    private List<Appointment> findAppointmentsCoveredBy(DoctorSchedule schedule) {
        if (!schedule.isActive()) {
            return List.of();
        }
        List<Appointment> upcoming = appointmentRepository.findByDoctor_IdAndStatusInAndStartAtAfter(
                schedule.getDoctor().getId(),
                Set.of(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED),
                Instant.now()
        );
        return upcoming.stream()
                .filter(a -> coversAppointment(schedule, a))
                .toList();
    }

    private void notifyAffectedAppointments(List<Appointment> previouslyCovered, Long doctorId, Long deletedScheduleId) {
        if (previouslyCovered.isEmpty()) {
            return;
        }
        for (Appointment appointment : previouslyCovered) {
            ZoneId zone = resolveZone(appointment.getPatientTimeZone());
            LocalDateTime localStart = LocalDateTime.ofInstant(appointment.getStartAt(), zone);
            List<DoctorSchedule> activeForDay = scheduleRepository
                    .findByDoctor_IdAndDayOfWeekAndActiveTrue(doctorId, localStart.getDayOfWeek());
            boolean stillCovered = activeForDay.stream()
                    .filter(s -> deletedScheduleId == null || !s.getId().equals(deletedScheduleId))
                    .anyMatch(s -> coversAppointment(s, appointment));

            if (!stillCovered) {
                String doctorName = appointment.getDoctor() != null ? appointment.getDoctor().getName() : "your doctor";
                notificationHelper.notifyUser(
                        appointment.getPatient().getId(),
                        "Doctor schedule changed",
                        "Dr. " + doctorName + "'s schedule or leave changed, affecting your appointment on "
                                + localStart.format(DISPLAY_FORMAT) + ". Please reschedule or contact reception.",
                        NotificationType.APPOINTMENT
                );
            }
        }
    }

    private boolean coversAppointment(DoctorSchedule schedule, Appointment appointment) {
        if (schedule.isOnCall() || schedule.getDayOfWeek() == null
                || schedule.getStartTime() == null || schedule.getEndTime() == null) {
            return false;
        }
        ZoneId zone = resolveZone(appointment.getPatientTimeZone());
        LocalDateTime localStart = LocalDateTime.ofInstant(appointment.getStartAt(), zone);
        LocalDate date = localStart.toLocalDate();
        LocalTime start = localStart.toLocalTime();

        if (schedule.getDayOfWeek() != date.getDayOfWeek()) {
            return false;
        }
        if (schedule.getValidFrom() != null && date.isBefore(schedule.getValidFrom())) {
            return false;
        }
        if (schedule.getValidUntil() != null && date.isAfter(schedule.getValidUntil())) {
            return false;
        }
        if (schedule.getBlockedDates() != null && schedule.getBlockedDates().contains(date)) {
            return false;
        }
        if (schedule.getLeaveDates() != null && schedule.getLeaveDates().contains(date)) {
            return false;
        }
        return !start.isBefore(schedule.getStartTime())
                && !start.plusMinutes(30).isAfter(schedule.getEndTime());
    }

    private ZoneId resolveZone(String timeZone) {
        if (timeZone == null || timeZone.isBlank()) {
            return DEFAULT_ZONE;
        }
        try {
            return ZoneId.of(timeZone);
        } catch (Exception e) {
            return DEFAULT_ZONE;
        }
    }

    private DoctorSchedule findSchedule(Long id) {
        return scheduleRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Doctor schedule not found"
                ));
    }

    private void validateDates(
            LocalDate validFrom,
            LocalDate validUntil,
            Set<LocalDate> blockedDates,
            Set<LocalDate> leaveDates
    ) {
        if (validFrom != null
                && validUntil != null
                && validUntil.isBefore(validFrom)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid-until date must be on or after valid-from date"
            );
        }

        validateDateSet(blockedDates, validFrom, validUntil, "Blocked");
        validateDateSet(leaveDates, validFrom, validUntil, "Leave");
    }

    private void validateDateSet(
            Set<LocalDate> dates,
            LocalDate validFrom,
            LocalDate validUntil,
            String label
    ) {
        if (dates == null) {
            return;
        }

        for (LocalDate date : dates) {
            if (date == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        label + " dates cannot contain null"
                );
            }

            if (validFrom != null && date.isBefore(validFrom)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        label + " date cannot be before valid-from"
                );
            }

            if (validUntil != null && date.isAfter(validUntil)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        label + " date cannot be after valid-until"
                );
            }
        }
    }

    private void validateNoOverlap(
            DoctorSchedule candidate,
            Long excludedId
    ) {
        if (!candidate.isActive() || candidate.isOnCall()
                || candidate.getDayOfWeek() == null
                || candidate.getStartTime() == null
                || candidate.getEndTime() == null) {
            return;
        }

        List<DoctorSchedule> existingSchedules =
                scheduleRepository
                        .findByDoctor_IdAndDayOfWeekAndActiveTrue(
                                candidate.getDoctor().getId(),
                                candidate.getDayOfWeek()
                        );

        for (DoctorSchedule existing : existingSchedules) {
            if (excludedId != null
                    && existing.getId().equals(excludedId)) {
                continue;
            }
            if (existing.isOnCall() || existing.getStartTime() == null || existing.getEndTime() == null) {
                continue;
            }

            boolean timesOverlap =
                    candidate.getStartTime().isBefore(existing.getEndTime())
                            && existing.getStartTime()
                            .isBefore(candidate.getEndTime());

            boolean datesOverlap = dateRangesOverlap(
                    candidate.getValidFrom(),
                    candidate.getValidUntil(),
                    existing.getValidFrom(),
                    existing.getValidUntil()
            );

            if (timesOverlap && datesOverlap) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "This schedule overlaps with another active schedule "
                                + "for the same doctor and day"
                );
            }
        }
    }

    private boolean dateRangesOverlap(
            LocalDate start1,
            LocalDate end1,
            LocalDate start2,
            LocalDate end2
    ) {
        boolean firstEndsAfterSecondStarts =
                end1 == null || start2 == null
                        || !end1.isBefore(start2);

        boolean secondEndsAfterFirstStarts =
                end2 == null || start1 == null
                        || !end2.isBefore(start1);

        return firstEndsAfterSecondStarts
                && secondEndsAfterFirstStarts;
    }

    private DoctorScheduleResponse toResponse(
            DoctorSchedule schedule
    ) {
        return DoctorScheduleResponse.from(schedule);
    }
}
