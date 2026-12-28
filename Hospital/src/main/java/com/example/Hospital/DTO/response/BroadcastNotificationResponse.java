package com.example.Hospital.DTO.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class BroadcastNotificationResponse {

    private int recipientCount;
    private int deviceCount;
}