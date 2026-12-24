package com.example.Hospital.Service;

import com.example.Hospital.Repository.UserRepository;
import com.example.Hospital.model.User;
import com.example.Hospital.model.enums.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PatientAccessService {

    private final UserRepository userRepository;

  @Transactional(readOnly = true)
    public boolean canAccessPatient(Long actorUserId, UserRole role, Long patientId) {
        if (patientId == null || patientId <= 0) {
            return false;
        }
        if (role == UserRole.ADMIN || role == UserRole.RECEPTION) {
            return true;
        }
        if (role != UserRole.PATIENT || actorUserId == null) {
            return false;
        }
        if (actorUserId.equals(patientId)) {
            return true;
        }
        return userRepository.findById(patientId)
                .filter(User::isActive)
                .map(User::getGuardian)
                .filter(g -> g != null && g.getId().equals(actorUserId))
                .isPresent();
    }

    @Transactional(readOnly = true)
    public List<Long> managedPatientIds(Long guardianId) {
        List<Long> ids = new ArrayList<>();
        ids.add(guardianId);
        userRepository.findByGuardian_IdAndActiveTrueOrderByCreatedAtAsc(guardianId)
                .forEach(dependent -> ids.add(dependent.getId()));
        return ids;
    }

    @Transactional(readOnly = true)
    public Long notificationRecipientForPatient(Long patientUserId) {
        if (patientUserId == null || patientUserId <= 0) {
            return null;
        }
        return userRepository.findById(patientUserId)
                .map(patient -> {
                    User guardian = patient.getGuardian();
                    return guardian != null ? guardian.getId() : patient.getId();
                })
                .orElse(null);
    }
}