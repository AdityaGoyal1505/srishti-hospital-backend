package com.example.Hospital.DTO.response;

import com.example.Hospital.model.enums.DependentRelationship;
import com.example.Hospital.model.enums.Gender;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;

@Getter
@Setter
public class DependentProfileResponse {

    private Long id;
    private String name;
    private DependentRelationship relationship;
    private LocalDate dateOfBirth;
    private Gender gender;
    private boolean profileCompleted;
    private Instant createdAt;
}