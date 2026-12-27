package com.example.Hospital.DTO.request;

import com.example.Hospital.model.enums.FeedbackTopic;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreatePatientFeedbackRequest {

    @Positive(message = "Appointment ID must be positive")
    private Long appointmentId;

    @Positive(message = "Patient ID must be positive")
    private Long patientId;

    @NotNull(message = "Rating is required")
    @Min(value = 1, message = "Rating must be at least 1")
    @Max(value = 5, message = "Rating cannot exceed 5")
    private Integer rating;

    @NotNull(message = "Topic is required")
    private FeedbackTopic topic;

    @Size(max = 5000, message = "Feedback cannot exceed 5000 characters")
    private String message;
}