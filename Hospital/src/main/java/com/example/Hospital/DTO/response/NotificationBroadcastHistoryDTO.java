package com.example.Hospital.DTO.response;

import com.example.Hospital.model.enums.NotificationBroadcastAudience;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class NotificationBroadcastHistoryDTO {

    private Long id;
    private String title;
    private String message;
    private String imageUrl;
    private NotificationBroadcastAudience audience;
    private String sentByName;
    private int recipientCount;
    private int deviceCount;
    private Instant createdAt;
}