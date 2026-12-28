
package com.example.Hospital.DTO.response;

import com.example.Hospital.model.enums.StaffPermission;

import java.time.Instant;
import java.util.List;

public record AdminUserResponse(
        Long id,
        String name,
        String email,
        String phone,
        String role,
        Long departmentId,
        boolean active,
        boolean profileCompleted,
        Instant createdAt,
        List<StaffPermission> staffPermissions
) {
}
