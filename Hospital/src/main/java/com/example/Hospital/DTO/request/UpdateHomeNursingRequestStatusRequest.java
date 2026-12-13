package com.example.Hospital.DTO.request;

import com.example.Hospital.model.enums.HomeNursingRequestStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateHomeNursingRequestStatusRequest(

        @NotNull(message = "Status is required")
        HomeNursingRequestStatus status

) {}
