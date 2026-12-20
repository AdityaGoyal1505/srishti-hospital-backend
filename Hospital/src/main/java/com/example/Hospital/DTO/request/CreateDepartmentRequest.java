package com.example.Hospital.DTO.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateDepartmentRequest(

        @NotBlank(message = "Department name is required")
        @Size(max = 60, message = "Department name cannot exceed 60 characters")
        String name,

        @Size(max = 2000, message = "Description cannot exceed 2000 characters")
        String description,

        @Size(max = 500, message = "Image URL cannot exceed 500 characters")
        @Pattern(
                regexp = "^(https?://.*)?$",
                message = "Image URL must start with http:// or https://"
        )
        String imageUrl

) {}