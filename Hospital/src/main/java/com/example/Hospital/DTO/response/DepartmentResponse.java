package com.example.Hospital.DTO.response;

public record DepartmentResponse(

        Long id,
        String name,
        String description,
        String imageUrl,
        boolean active

) {}