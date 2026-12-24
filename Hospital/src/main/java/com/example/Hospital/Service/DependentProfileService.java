package com.example.Hospital.Service;

import com.example.Hospital.DTO.request.DependentProfileRequest;
import com.example.Hospital.DTO.response.DependentProfileResponse;
import com.example.Hospital.Repository.UserRepository;
import com.example.Hospital.model.User;
import com.example.Hospital.model.enums.UserRole;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class DependentProfileService {

    private static final int MAX_DEPENDENTS = 10;

    private final UserRepository userRepository;

    public DependentProfileService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<DependentProfileResponse> listDependents(Long guardianUserId) {
        User guardian = requireGuardian(guardianUserId);
        return userRepository.findByGuardian_IdAndActiveTrueOrderByCreatedAtAsc(guardian.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public DependentProfileResponse createDependent(Long guardianUserId, DependentProfileRequest req) {
        User guardian = requireGuardian(guardianUserId);
        if (userRepository.countByGuardian_IdAndActiveTrue(guardian.getId()) >= MAX_DEPENDENTS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Maximum number of family members reached");
        }

        User dependent = new User();
        dependent.setName(req.name().trim());
        dependent.setRole(UserRole.PATIENT);
        dependent.setGuardian(guardian);
        dependent.setRelationship(req.relationship());
        dependent.setDateOfBirth(req.dateOfBirth());
        dependent.setGender(req.gender());
        dependent.setProfileCompleted(true);
        dependent.setActive(true);
        dependent.setPhone(null);
        dependent.setEmail(null);
        dependent.setPasswordHash(null);

        return mapToResponse(userRepository.save(dependent));
    }

    @Transactional
    public DependentProfileResponse updateDependent(Long guardianUserId, Long dependentId, DependentProfileRequest req) {
        User guardian = requireGuardian(guardianUserId);
        User dependent = userRepository.findByIdAndGuardian_Id(dependentId, guardian.getId())
                .filter(User::isActive)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Family member not found"));

        dependent.setName(req.name().trim());
        dependent.setRelationship(req.relationship());
        dependent.setDateOfBirth(req.dateOfBirth());
        dependent.setGender(req.gender());

        return mapToResponse(userRepository.save(dependent));
    }

    @Transactional
    public void deactivateDependent(Long guardianUserId, Long dependentId) {
        User guardian = requireGuardian(guardianUserId);
        User dependent = userRepository.findByIdAndGuardian_Id(dependentId, guardian.getId())
                .filter(User::isActive)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Family member not found"));

        // Soft delete only — appointments stay in hospital records but leave the guardian app.
        dependent.setActive(false);
        userRepository.save(dependent);
    }

    private User requireGuardian(Long userId) {
        User user = userRepository.findById(userId)
                .filter(User::isActive)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Active user not found"));
        if (user.getRole() != UserRole.PATIENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only patients can manage family members");
        }
        if (user.getGuardian() != null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Family members cannot add other family members");
        }
        return user;
    }

    private DependentProfileResponse mapToResponse(User dependent) {
        DependentProfileResponse response = new DependentProfileResponse();
        response.setId(dependent.getId());
        response.setName(dependent.getName());
        response.setRelationship(dependent.getRelationship());
        response.setDateOfBirth(dependent.getDateOfBirth());
        response.setGender(dependent.getGender());
        response.setProfileCompleted(dependent.isProfileCompleted());
        response.setCreatedAt(dependent.getCreatedAt());
        return response;
    }
}