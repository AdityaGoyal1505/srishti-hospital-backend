package com.example.Hospital.Service;

import com.example.Hospital.Repository.UserRepository;
import com.example.Hospital.model.User;
import com.example.Hospital.model.enums.NotificationType;
import com.example.Hospital.model.enums.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;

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
    private final PatientAccessService patientAccessService;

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
