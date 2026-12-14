package com.example.Hospital.DTO.response;


import java.time.Instant;

// Used in the list. It has no body.
public record BlogSummaryResponse(

        Long id,
        String slug,
        String title,
        String excerpt,
        String category,
        String imageUrl,
        String author,
        Instant publishedAt,
        Integer readMinutes,
        boolean active

) {}