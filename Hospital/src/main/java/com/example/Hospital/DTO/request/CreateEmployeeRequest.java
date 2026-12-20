package com.example.Hospital.DTO.request;

import com.example.Hospital.model.enums.EmployeeShift;
import com.example.Hospital.model.enums.EmploymentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateEmployeeRequest(

        @NotNull(message = "User ID is required")
        @Positive(message = "User ID must be positive")
        Long userId,

        @NotBlank(message = "Department is required")
        @Size(max = 100, message = "Department cannot exceed 100 characters")
        String department,

        @NotBlank(message = "Designation is required")
        @Size(max = 120, message = "Designation cannot exceed 120 characters")
        String designation,

        @NotNull(message = "Employment type is required")
        EmploymentType employmentType,

        @NotNull(message = "Shift is required")
        EmployeeShift shift,

        LocalDate joiningDate,

        @Size(max = 500, message = "Photo URL cannot exceed 500 characters")
        String photoUrl,

        @Size(max = 2000, message = "Description cannot exceed 2000 characters")
        String description

) {}
