package com.example.Hospital.DTO.response;

import java.time.Instant;

public record BlogResponse(

        Long id,
        String slug,
        String title,
        String excerpt,
        String category,
        String imageUrl,
        String author,
        Instant publishedAt,
        Integer readMinutes,
        String body,
        boolean active

) {}