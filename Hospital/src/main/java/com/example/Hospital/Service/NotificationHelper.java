package com.example.Hospital.Service;

import com.example.Hospital.Repository.DeviceTokenRepository;
import com.example.Hospital.Repository.UserRepository;
import com.example.Hospital.model.DeviceToken;
import com.example.Hospital.model.User;
import com.example.Hospital.model.enums.NotificationBroadcastAudience;
import com.example.Hospital.model.enums.NotificationType;
import com.example.Hospital.model.enums.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Helper for dispatching in-app notifications with safe length clamping and role fan-out.
 */
@Component
@RequiredArgsConstructor
public class NotificationHelper {

    private static final int MAX_TITLE = 150;
    private static final int MAX_MESSAGE = 500;

    private final NotificationService notificationService;
    private final UserRepository userRepository;
    private final DeviceTokenRepository deviceTokenRepository;
    private final PatientAccessService patientAccessService;

    public record BroadcastResult(int recipientCount, int deviceCount) {}

    public void notifyPatient(Long patientUserId, String title, String message, NotificationType type) {
        notifyUser(patientAccessService.notificationRecipientForPatient(patientUserId), title, message, type);
    }

    public void notifyUser(Long userId, String title, String message, NotificationType type) {
        if (userId == null || userId <= 0) {
            return;
        }
        notificationService.create(userId, clamp(title, MAX_TITLE), clamp(message, MAX_MESSAGE), type);
    }

    public void notifyRoles(Collection<UserRole> roles,
                            Long excludeUserId,
                            String title,
                            String message,
                            NotificationType type) {
        List<User> recipients = userRepository.findByRoleInAndActiveTrue(roles);
        for (User recipient : recipients) {
            if (excludeUserId != null && recipient.getId().equals(excludeUserId)) {
                continue;
            }
            notifyUser(recipient.getId(), title, message, type);
        }
    }

    /**
     * In-app + push only for accounts with a registered device token (push enabled in the app).
     * Push delivery still requires {@code APP_PUSH_ENABLED=true} on the server.
     */
    public BroadcastResult broadcast(
            NotificationBroadcastAudience audience,
            Long excludeUserId,
            String title,
            String message,
            String imageUrl) {
        Collection<UserRole> roles =
                switch (audience) {
                    case PATIENTS -> List.of(UserRole.PATIENT);
                    case DOCTORS -> List.of(UserRole.DOCTOR);
                    case RECEPTION -> List.of(UserRole.RECEPTION);
                    case ALL -> Arrays.asList(UserRole.values());
                };
        List<DeviceToken> devices = deviceTokenRepository.findAllByActiveRoleIn(roles);
        Set<Long> recipientIds = new LinkedHashSet<>();
        int deviceCount = 0;
        for (DeviceToken device : devices) {
            Long userId = device.getUserId();
            if (excludeUserId != null && excludeUserId.equals(userId)) {
                continue;
            }
            deviceCount++;
            recipientIds.add(userId);
        }
        String cleanTitle = clamp(title, MAX_TITLE);
        String cleanMessage = clamp(message, MAX_MESSAGE);
        for (Long userId : recipientIds) {
            notificationService.create(
                    userId, cleanTitle, cleanMessage, NotificationType.GENERAL, imageUrl);
        }
        return new BroadcastResult(recipientIds.size(), deviceCount);
    }

    private static String clamp(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        if (trimmed.length() <= maxLength) {
            return trimmed;
        }
        return trimmed.substring(0, maxLength - 3) + "...";
    }
}
