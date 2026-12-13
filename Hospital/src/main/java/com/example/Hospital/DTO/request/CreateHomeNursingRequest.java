package com.example.Hospital.DTO.request;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateHomeNursingRequest(

        @NotNull(message = "Service ID is required")
        @Positive(message = "Service ID must be positive")
        Long serviceId,

        @NotBlank(message = "Address is required")
        @Size(max = 500, message = "Address cannot exceed 500 characters")
        String address,

        @FutureOrPresent(message = "Preferred date cannot be in the past")
        LocalDate preferredDate,

        @Size(max = 50, message = "Preferred time slot cannot exceed 50 characters")
        String preferredTimeSlot

) {}
