
package com.example.Hospital.Controller;

import com.example.Hospital.DTO.request.CompleteProfileRequest;
import com.example.Hospital.DTO.request.DependentProfileRequest;
import com.example.Hospital.DTO.request.UpdateProfileRequest;
import com.example.Hospital.DTO.response.DependentProfileResponse;
import com.example.Hospital.DTO.response.UserResponse;
import com.example.Hospital.Service.DependentProfileService;
import com.example.Hospital.Service.UserProfileService;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/users")
public class UserProfileController {

    private final UserProfileService userProfileService;
    private final DependentProfileService dependentProfileService;

    public UserProfileController(
            UserProfileService userProfileService,
            DependentProfileService dependentProfileService) {
        this.userProfileService = userProfileService;
        this.dependentProfileService = dependentProfileService;
    }

    @GetMapping("/me")
    public UserResponse getMyProfile(Authentication authentication) {

        Long userId = getAuthenticatedUserId(authentication);

        return userProfileService.getMyProfile(userId);
    }

    @PutMapping("/me")
    public UserResponse updateMyProfile(Authentication authentication, @Valid @RequestBody UpdateProfileRequest request) {

        Long userId = getAuthenticatedUserId(authentication);

        return userProfileService.updateMyProfile(userId, request);
    }

    @PutMapping("/me/complete")
    public UserResponse completeUserProfile(Authentication auth,@Valid @RequestBody CompleteProfileRequest req){
        Long userId=getAuthenticatedUserId(auth);
        return userProfileService.completeTheProfile(userId,req);
    }

    @GetMapping("/me/dependents")
    public List<DependentProfileResponse> listDependents(Authentication authentication) {
        return dependentProfileService.listDependents(getAuthenticatedUserId(authentication));
    }

    @PostMapping("/me/dependents")
    public DependentProfileResponse createDependent(
            Authentication authentication,
            @Valid @RequestBody DependentProfileRequest request) {
        return dependentProfileService.createDependent(getAuthenticatedUserId(authentication), request);
    }

    @PutMapping("/me/dependents/{id}")
    public DependentProfileResponse updateDependent(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody DependentProfileRequest request) {
        return dependentProfileService.updateDependent(getAuthenticatedUserId(authentication), id, request);
    }

    @DeleteMapping("/me/dependents/{id}")
    public void deleteDependent(Authentication authentication, @PathVariable Long id) {
        dependentProfileService.deactivateDependent(getAuthenticatedUserId(authentication), id);
    }
    private Long getAuthenticatedUserId(Authentication authentication) {

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        }

        if (!(authentication.getPrincipal() instanceof Jwt jwt)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid authentication principal");
        }

        return Long.valueOf(jwt.getSubject());
    }
}
