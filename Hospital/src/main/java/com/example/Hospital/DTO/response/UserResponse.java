
package com.example.Hospital.DTO.response;

import com.example.Hospital.model.enums.Gender;
import com.example.Hospital.model.enums.StaffPermission;
import com.example.Hospital.model.enums.UserRole;

import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
public class UserResponse {

    private Long id;
    private String name;
    private String email;
    private String phone;
    private UserRole role;

    private Long departmentId;
    private String departmentName;

    private boolean profileCompleted;
    private boolean active;
    private Instant createdAt;

    private LocalDate dateOfBirth;
    private Gender gender;

    private List<StaffPermission> staffPermissions;
}
