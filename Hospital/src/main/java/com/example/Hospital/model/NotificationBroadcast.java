package com.example.Hospital.model;

import com.example.Hospital.model.enums.NotificationBroadcastAudience;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(
        name = "notification_broadcast",
        indexes = @Index(name = "idx_notification_broadcast_created", columnList = "created_at"))
@Getter
@Setter
public class NotificationBroadcast {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(name = "image_url", length = 512)
    private String imageUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NotificationBroadcastAudience audience;

    @Column(name = "sent_by_user_id", nullable = false)
    private Long sentByUserId;

    @Column(name = "recipient_count", nullable = false)
    private int recipientCount;

    @Column(name = "device_count", nullable = false)
    private int deviceCount;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}