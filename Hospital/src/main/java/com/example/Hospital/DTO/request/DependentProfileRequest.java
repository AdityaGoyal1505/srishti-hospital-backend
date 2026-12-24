package com.example.Hospital.DTO.request;

import com.example.Hospital.model.enums.DependentRelationship;
import com.example.Hospital.model.enums.Gender;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record DependentProfileRequest(

        @NotBlank(message = "Name is required")
        @Size(max = 120)
        String name,

        @NotNull(message = "Relationship is required")
        DependentRelationship relationship,

        @NotNull(message = "Date of birth is required")
        @Past(message = "Date of birth must be in the past")
        LocalDate dateOfBirth,

        @NotNull(message = "Gender is required")
        Gender gender
) {}