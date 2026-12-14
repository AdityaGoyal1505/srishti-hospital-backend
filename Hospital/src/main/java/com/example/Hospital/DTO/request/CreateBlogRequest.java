package com.example.Hospital.DTO.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record CreateBlogRequest(

        // Optional. If it is empty, the slug is made from the title.
        @Size(max = 150, message = "Slug cannot exceed 150 characters")
        @Pattern(regexp = "^$|^[a-z0-9]+(-[a-z0-9]+)*$",
                message = "Slug must be lowercase letters, numbers and hyphens only")
        String slug,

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

        // If empty, the current time is used.
        Instant publishedAt,

        @Positive(message = "Read minutes must be greater than zero")
        @Max(value = 600, message = "Read minutes cannot exceed 600")
        Integer readMinutes,

        @NotBlank(message = "Body is required")
        @Size(max = 100000, message = "Body cannot exceed 100000 characters")
        String body,

        // If empty, the blog is active.
        Boolean active

) {}