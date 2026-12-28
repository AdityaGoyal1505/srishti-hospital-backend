package com.example.Hospital.event;

import com.example.Hospital.model.enums.NotificationType;

public record NotificationCreatedEvent(
        Long userId,
        Long notificationId,
        String title,
        String message,
        NotificationType type,
        String imageUrl) {
}