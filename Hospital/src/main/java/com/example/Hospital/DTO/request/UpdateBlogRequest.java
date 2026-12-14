package com.example.Hospital.DTO.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.Instant;

// There is no slug here on purpose: it never changes after the blog is created.
public record UpdateBlogRequest(

        @NotBlank(message = "Title is required")
        @Size(max = 120, message = "Title cannot exceed 120 characters")
        String title,

        @NotBlank(message = "Excerpt is required")
        @Size(max = 220, message = "Excerpt cannot exceed 220 characters")
        String excerpt,

        @NotBlank(message = "Category is required")
        @Size(max = 100, message = "Category cannot exceed 100 characters")
        String category,

        @NotBlank(message = "Image URL is required")
        @Size(max = 500, message = "Image URL cannot exceed 500 characters")
        String imageUrl,

        @NotBlank(message = "Author is required")
        @Size(max = 150, message = "Author cannot exceed 150 characters")
        String author,

        // If empty, the old value is kept.
        Instant publishedAt,

        @Positive(message = "Read minutes must be greater than zero")
        @Max(value = 600, message = "Read minutes cannot exceed 600")
        Integer readMinutes,

        @NotBlank(message = "Body is required")
        @Size(max = 100000, message = "Body cannot exceed 100000 characters")
        String body,

        // If empty, the old value is kept.
        Boolean active

) {}