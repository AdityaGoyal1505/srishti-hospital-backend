package com.example.Hospital.DTO.response;

import com.example.Hospital.model.Employee;
import com.example.Hospital.model.User;
import com.example.Hospital.model.enums.EmployeeShift;
import com.example.Hospital.model.enums.EmploymentType;
import com.example.Hospital.model.enums.UserRole;

import java.time.Instant;
import java.time.LocalDate;

public record EmployeeResponse(

        Long id,
        UserSummary user,
        String department,
        String designation,
        EmploymentType employmentType,
        EmployeeShift shift,
        LocalDate joiningDate,
        String photoUrl,
        String description,
        boolean active,
        Instant createdAt,
        Instant updatedAt

) {
    public record UserSummary(
            Long id,
            String name,
            String phone,
            String email,
            UserRole role,
            boolean active
    ) {}

    public static EmployeeResponse from(Employee employee) {
        User u = employee.getUser();
        return new EmployeeResponse(
                employee.getId(),
                new UserSummary(
                        u.getId(),
                        u.getName(),
                        u.getPhone(),
                        u.getEmail(),
                        u.getRole(),
                        u.isActive()
                ),
                employee.getDepartment(),
                employee.getDesignation(),
                employee.getEmploymentType(),
                employee.getShift(),
                employee.getJoiningDate(),
                employee.getPhotoUrl(),
                employee.getDescription(),
                employee.isActive(),
                employee.getCreatedAt(),
                employee.getUpdatedAt()
        );
    }
}
