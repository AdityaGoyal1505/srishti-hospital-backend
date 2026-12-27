package com.example.Hospital.Service;

import com.example.Hospital.DTO.request.CreatePatientFeedbackRequest;
import com.example.Hospital.DTO.response.PatientFeedbackResponse;
import com.example.Hospital.Repository.AppointmentRepository;
import com.example.Hospital.Repository.PatientFeedbackRepository;
import com.example.Hospital.Repository.UserRepository;
import com.example.Hospital.model.Appointment;
import com.example.Hospital.model.PatientFeedback;
import com.example.Hospital.model.User;
import com.example.Hospital.model.enums.AppointmentStatus;
import com.example.Hospital.model.enums.NotificationType;
import com.example.Hospital.model.enums.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class PatientFeedbackService {

    private static final Set<AppointmentStatus> RATEABLE_STATUSES =
            EnumSet.of(AppointmentStatus.COMPLETED);

    private final PatientFeedbackRepository patientFeedbackRepository;
    private final AppointmentRepository appointmentRepository;
    private final UserRepository userRepository;
    private final PatientAccessService patientAccessService;
    private final NotificationHelper notificationHelper;

    @Transactional
    public PatientFeedbackResponse create(CreatePatientFeedbackRequest request) {
        User actor = getAuthenticatedUser();
        if (actor.getRole() != UserRole.PATIENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only patients can submit feedback");
        }

        User patient = resolvePatient(actor, request.getPatientId());

        Appointment appointment = null;
        if (request.getAppointmentId() != null) {
            appointment = appointmentRepository
                    .findById(request.getAppointmentId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found"));

            if (!patient.getId().equals(appointment.getPatient().getId())) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "This booking does not belong to the selected patient");
            }

            if (!RATEABLE_STATUSES.contains(appointment.getStatus())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Feedback is only allowed for completed bookings");
            }

            if (patientFeedbackRepository.existsByAppointment_IdAndPatient_Id(
                    appointment.getId(), patient.getId())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Feedback has already been submitted for this booking");
            }
        }

        PatientFeedback feedback = new PatientFeedback();
        feedback.setPatient(patient);
        feedback.setAppointment(appointment);
        feedback.setRating(request.getRating());
        feedback.setTopic(request.getTopic());
        String message = request.getMessage();
        feedback.setMessage(message != null ? message.trim() : "");

        PatientFeedback saved = patientFeedbackRepository.save(feedback);

        String summary = saved.getRating() + "/5 · " + saved.getTopic();
        notificationHelper.notifyRoles(
                EnumSet.of(UserRole.ADMIN, UserRole.RECEPTION),
                null,
                "New patient feedback",
                patient.getName() + ": " + summary
                        + (appointment != null ? " (booking #" + appointment.getId() + ")" : ""),
                NotificationType.GENERAL);

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<PatientFeedbackResponse> getMyFeedback() {
        User actor = getAuthenticatedUser();
        if (actor.getRole() != UserRole.PATIENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only patients can view their feedback");
        }
        List<Long> patientIds = patientAccessService.managedPatientIds(actor.getId());
        return patientFeedbackRepository.findByPatient_IdInOrderByCreatedAtDesc(patientIds).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PatientFeedbackResponse getForAppointment(Long appointmentId) {
        User actor = getAuthenticatedUser();
        Appointment appointment = appointmentRepository
                .findById(appointmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found"));

        boolean allowed = actor.getRole() == UserRole.ADMIN
                || actor.getRole() == UserRole.RECEPTION
                || (actor.getRole() == UserRole.PATIENT
                        && patientAccessService.canAccessPatient(
                                actor.getId(), actor.getRole(), appointment.getPatient().getId()));
        if (!allowed) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot view feedback for this booking");
        }

        return patientFeedbackRepository
                .findByAppointment_IdAndPatient_Id(appointmentId, appointment.getPatient().getId())
                .map(this::toResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No feedback for this booking"));
    }

    @Transactional(readOnly = true)
    public Page<PatientFeedbackResponse> getAll(Pageable pageable) {
        User actor = getAuthenticatedUser();
        if (actor.getRole() != UserRole.ADMIN
                && actor.getRole() != UserRole.RECEPTION
                && actor.getRole() != UserRole.SUB_ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Staff access required");
        }
        return patientFeedbackRepository.findAll(pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public PatientFeedbackResponse getById(Long id) {
        User actor = getAuthenticatedUser();
        PatientFeedback feedback = patientFeedbackRepository
                .findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Feedback not found"));

        boolean allowed = actor.getRole() == UserRole.ADMIN
                || actor.getRole() == UserRole.RECEPTION
                || (actor.getRole() == UserRole.PATIENT
                        && patientAccessService.canAccessPatient(
                                actor.getId(), actor.getRole(), feedback.getPatient().getId()));
        if (!allowed) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot view this feedback");
        }
        return toResponse(feedback);
    }

    private User resolvePatient(User actor, Long requestedPatientId) {
        if (requestedPatientId == null || requestedPatientId.equals(actor.getId())) {
            return actor;
        }
        if (!patientAccessService.canAccessPatient(actor.getId(), actor.getRole(), requestedPatientId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot submit feedback for this patient");
        }
        return userRepository
                .findById(requestedPatientId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found"));
    }

    private User getAuthenticatedUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid authentication");
        }

        final Long userId;
        try {
            userId = Long.valueOf(jwt.getSubject());
        } catch (NumberFormatException ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "JWT subject is not a valid user ID");
        }

        return userRepository
                .findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authenticated user was not found"));
    }

    private PatientFeedbackResponse toResponse(PatientFeedback feedback) {
        return PatientFeedbackResponse.builder()
                .id(feedback.getId())
                .patientId(feedback.getPatient().getId())
                .patientName(feedback.getPatient().getName())
                .appointmentId(
                        feedback.getAppointment() != null ? feedback.getAppointment().getId() : null)
                .rating(feedback.getRating())
                .topic(feedback.getTopic())
                .message(feedback.getMessage())
                .createdAt(feedback.getCreatedAt())
                .updatedAt(feedback.getUpdatedAt())
                .build();
    }
}