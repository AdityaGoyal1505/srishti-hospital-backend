package com.example.Hospital.Service.impl;

import com.example.Hospital.model.enums.PushResult;
import com.example.Hospital.Service.PushSender;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@ConditionalOnProperty(prefix = "app.push", name = "enabled", havingValue = "false", matchIfMissing = true)
public class NoOpPushSender implements PushSender {

    @Override
    public PushResult send(String deviceToken, String title, String body) {
        return send(deviceToken, title, body, Map.of());
    }

    @Override
    public PushResult send(String deviceToken, String title, String body, Map<String, String> data) {
        log.info("Push skipped (push is disabled)");
        return PushResult.SKIPPED;
    }
}