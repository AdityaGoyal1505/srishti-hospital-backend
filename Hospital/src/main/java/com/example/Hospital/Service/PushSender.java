package com.example.Hospital.Service;

import com.example.Hospital.model.enums.PushResult;
import java.util.Map;

public interface PushSender {

    PushResult send(String deviceToken, String title, String body);

    PushResult send(String deviceToken, String title, String body, Map<String, String> data);

    default PushResult send(
            String deviceToken,
            String title,
            String body,
            Map<String, String> data,
            String imageUrl) {
        return send(deviceToken, title, body, data);
    }
}