package com.example.Hospital.DTO.response;

import java.time.Instant;

public record PatientStoryResponse(

        Long id,
        String patientName,
        String treatment,
        Long departmentId,
        String departmentName,
        String quote,
        String posterUrl,
        String videoUrl,
        Integer durationSeconds,
        boolean consentGiven,
        Integer displayOrder,
        boolean active,
        Instant publishedAt

) {}