package com.example.Hospital.model;

import com.example.Hospital.model.enums.HomeNursingRequestStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
        name = "home_nursing_requests",
        indexes = {
                @Index(name = "idx_home_nursing_req_user_id", columnList = "user_id"),
                @Index(name = "idx_home_nursing_req_service_id", columnList = "service_id"),
                @Index(name = "idx_home_nursing_req_status", columnList = "status"),
                @Index(name = "idx_home_nursing_req_created_at", columnList = "createdAt")
        }
)
@Getter
@Setter
@NoArgsConstructor
public class HomeNursingRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_id", nullable = false)
    private HomeNursingService service;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String address;

    @Column(name = "preferred_date")
    private LocalDate preferredDate;

    @Column(name = "preferred_time_slot", length = 50)
    private String preferredTimeSlot;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private HomeNursingRequestStatus status = HomeNursingRequestStatus.PENDING;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
        if (status == null) {
            status = HomeNursingRequestStatus.PENDING;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
