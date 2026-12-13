package com.example.Hospital.DTO.response;

import com.example.Hospital.model.enums.HomeNursingRequestStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record HomeNursingRequestResponse(

        Long id,
        ServiceSummary service,
        UserSummary user,
        String address,
        LocalDate preferredDate,
        String preferredTimeSlot,
        HomeNursingRequestStatus status,
        Instant createdAt,
        Instant updatedAt

) {
    public record ServiceSummary(
            Long id,
            String name,
            BigDecimal price
    ) {}

    public record UserSummary(
            Long id,
            String name,
            String phone,
            String email
    ) {}
}
