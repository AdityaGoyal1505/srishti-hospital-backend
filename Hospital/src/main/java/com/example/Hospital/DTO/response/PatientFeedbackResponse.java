package com.example.Hospital.DTO.response;

import com.example.Hospital.model.enums.FeedbackTopic;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PatientFeedbackResponse {

    private Long id;

    private Long patientId;
    private String patientName;

    private Long appointmentId;

    private Integer rating;
    private FeedbackTopic topic;
    private String message;

    private Instant createdAt;
    private Instant updatedAt;
}