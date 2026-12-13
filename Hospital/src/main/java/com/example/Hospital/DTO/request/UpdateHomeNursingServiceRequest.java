package com.example.Hospital.DTO.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record UpdateHomeNursingServiceRequest(

        @NotBlank(message = "Service name is required")
        @Size(max = 120, message = "Service name cannot exceed 120 characters")
        String name,

        @NotBlank(message = "Description is required")
        @Size(max = 1000, message = "Description cannot exceed 1000 characters")
        String description,

        @DecimalMin(value = "0.00", message = "Price cannot be negative")
        BigDecimal price

) {}
