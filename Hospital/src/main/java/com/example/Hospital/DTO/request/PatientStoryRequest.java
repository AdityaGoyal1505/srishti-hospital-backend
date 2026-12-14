package com.example.Hospital.DTO.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.Instant;

// Used for both create (POST) and update (PUT).
public record PatientStoryRequest(

        @NotBlank(message = "Patient name is required")
        @Size(max = 100, message = "Patient name cannot exceed 100 characters")
        String patientName,

        @NotBlank(message = "Treatment is required")
        @Size(max = 150, message = "Treatment cannot exceed 150 characters")
        String treatment,

        // Optional link to a department.
        Long departmentId,

        // Required unless departmentId is given (then the department's name is used).
        @Size(max = 100, message = "Department name cannot exceed 100 characters")
        String departmentName,

        @NotBlank(message = "Quote is required")
        @Size(max = 160, message = "Quote cannot exceed 160 characters")
        String quote,

        @NotBlank(message = "Poster URL is required")
        @Size(max = 500, message = "Poster URL cannot exceed 500 characters")
        String posterUrl,

        @NotBlank(message = "Video URL is required")
        @Size(max = 500, message = "Video URL cannot exceed 500 characters")
        String videoUrl,

        @Positive(message = "Duration must be greater than zero")
        Integer durationSeconds,

        @NotNull(message = "Consent flag is required")
        Boolean consentGiven,

        @PositiveOrZero(message = "Display order cannot be negative")
        Integer displayOrder,

        // If empty: a new story is inactive, an updated story keeps its old value.
        Boolean active,

        // If empty: now for a new story, the old value for an updated one.
        Instant publishedAt

) {}