package com.example.Hospital;

import com.example.Hospital.DTO.request.DependentProfileRequest;
import com.example.Hospital.Service.DependentProfileService;
import com.example.Hospital.Service.PatientAccessService;
import com.example.Hospital.model.User;
import com.example.Hospital.model.enums.DependentRelationship;
import com.example.Hospital.model.enums.Gender;
import com.example.Hospital.model.enums.UserRole;
import com.example.Hospital.Repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class DependentPatientFlowTest {

    @Autowired
    private DependentProfileService dependentProfileService;

    @Autowired
    private PatientAccessService patientAccessService;

    @Autowired
    private UserRepository userRepository;

    @Test
    void guardianCanManageDependent_accessControl() {
        User guardian = new User();
        guardian.setName("Raj Sharma");
        guardian.setPhone("+919990001111");
        guardian.setRole(UserRole.PATIENT);
        guardian.setActive(true);
        guardian.setProfileCompleted(true);
        guardian = userRepository.save(guardian);

        User stranger = new User();
        stranger.setName("Other Patient");
        stranger.setPhone("+919990002222");
        stranger.setRole(UserRole.PATIENT);
        stranger.setActive(true);
        stranger.setProfileCompleted(true);
        stranger = userRepository.save(stranger);

        var dependent = dependentProfileService.createDependent(
                guardian.getId(),
                new DependentProfileRequest(
                        "Ananya Sharma",
                        DependentRelationship.DAUGHTER,
                        LocalDate.of(2018, 5, 12),
                        Gender.FEMALE));

        assertTrue(patientAccessService.canAccessPatient(
                guardian.getId(), UserRole.PATIENT, dependent.getId()));
        assertFalse(patientAccessService.canAccessPatient(
                stranger.getId(), UserRole.PATIENT, dependent.getId()));
        assertEquals(2, patientAccessService.managedPatientIds(guardian.getId()).size());
        assertEquals(guardian.getId(), patientAccessService.notificationRecipientForPatient(dependent.getId()));
    }
}