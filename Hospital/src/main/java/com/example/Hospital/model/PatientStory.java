package com.example.Hospital.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(
        name = "patient_stories",
        indexes = {
                @Index(name = "idx_patient_story_active_order", columnList = "active, display_order"),
                @Index(name = "idx_patient_story_department", columnList = "department_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
public class PatientStory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Display name only, for example "Meera S."
    @Column(name = "patient_name", nullable = false, length = 100)
    private String patientName;

    @Column(nullable = false, length = 150)
    private String treatment;

    // Optional link to a department.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;

    // Shown on the card. Free text, because it can be a label such as "International patients".
    @Column(name = "department_name", nullable = false, length = 100)
    private String departmentName;

    @Column(nullable = false, length = 300)
    private String quote;

    @Column(name = "poster_url", nullable = false, length = 500)
    private String posterUrl;

    @Column(name = "video_url", nullable = false, length = 500)
    private String videoUrl;

    @Column(name = "duration_seconds")
    private Integer durationSeconds;

    // Written consent from the patient. A story can only be active when this is true.
    @Column(name = "consent_given", nullable = false)
    private boolean consentGiven;

    @Column(name = "display_order")
    private Integer displayOrder;

    @Column(nullable = false)
    private boolean active = false;

    @Column(name = "published_at", nullable = false)
    private Instant publishedAt;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
        if (publishedAt == null) {
            publishedAt = now;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}