package com.example.Hospital.event;

import com.example.Hospital.Repository.DeviceTokenRepository;
import com.example.Hospital.Service.PushSender;
import com.example.Hospital.model.DeviceToken;
import com.example.Hospital.model.enums.NotificationType;
import com.example.Hospital.model.enums.PushResult;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class PushNotificationListener {

    private final DeviceTokenRepository deviceTokenRepository;
    private final PushSender pushSender;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onNotificationCreated(NotificationCreatedEvent event) {
        try {
            List<DeviceToken> devices = deviceTokenRepository.findByUserId(event.userId());
            Map<String, String> data =
                    pushData(event.notificationId(), event.type(), event.imageUrl());
            for (DeviceToken device : devices) {
                PushResult result =
                        pushSender.send(
                                device.getToken(),
                                event.title(),
                                event.message(),
                                data,
                                event.imageUrl());
                if (result == PushResult.SENT) {
                    log.info("Push sent to user {} device {}", event.userId(), device.getId());
                } else if (result == PushResult.SKIPPED) {
                    log.warn(
                            "Push skipped for user {} — enable APP_PUSH_ENABLED on the server",
                            event.userId());
                }
                if (result == PushResult.INVALID_TOKEN) {
                    deviceTokenRepository.delete(device);
                }
            }
        } catch (RuntimeException e) {
            log.warn("Push delivery failed for user {} ({})", event.userId(), e.getClass().getSimpleName());
        }
    }

    private static Map<String, String> pushData(Long notificationId, NotificationType type) {
        Map<String, String> data = new LinkedHashMap<>();
        if (notificationId != null) {
            data.put("notificationId", String.valueOf(notificationId));
        }
        if (type != null) {
            data.put("type", type.name());
        }
        return data;
    }

    private static Map<String, String> pushData(
            Long notificationId, NotificationType type, String imageUrl) {
        Map<String, String> data = pushData(notificationId, type);
        if (imageUrl != null && !imageUrl.isBlank()) {
            data.put("imageUrl", imageUrl.trim());
        }
        return data;
    }
}