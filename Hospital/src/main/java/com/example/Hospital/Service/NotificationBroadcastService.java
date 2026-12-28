package com.example.Hospital.Service;

import com.example.Hospital.DTO.response.NotificationBroadcastHistoryDTO;
import com.example.Hospital.Repository.NotificationBroadcastRepository;
import com.example.Hospital.Repository.UserRepository;
import com.example.Hospital.model.NotificationBroadcast;
import com.example.Hospital.model.enums.NotificationBroadcastAudience;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationBroadcastService {

    private final NotificationBroadcastRepository notificationBroadcastRepository;
    private final UserRepository userRepository;

    @Transactional
    public void record(
            Long sentByUserId,
            String title,
            String message,
            NotificationBroadcastAudience audience,
            int recipientCount,
            int deviceCount,
            String imageUrl) {
        NotificationBroadcast row = new NotificationBroadcast();
        row.setSentByUserId(sentByUserId);
        row.setTitle(title);
        row.setMessage(message);
        row.setImageUrl(imageUrl);
        row.setAudience(audience);
        row.setRecipientCount(recipientCount);
        row.setDeviceCount(deviceCount);
        notificationBroadcastRepository.save(row);
    }

    @Transactional(readOnly = true)
    public Page<NotificationBroadcastHistoryDTO> history(Pageable pageable) {
        return notificationBroadcastRepository
                .findAllByOrderByCreatedAtDesc(pageable)
                .map(this::toHistory);
    }

    private NotificationBroadcastHistoryDTO toHistory(NotificationBroadcast row) {
        NotificationBroadcastHistoryDTO dto = new NotificationBroadcastHistoryDTO();
        dto.setId(row.getId());
        dto.setTitle(row.getTitle());
        dto.setMessage(row.getMessage());
        dto.setImageUrl(row.getImageUrl());
        dto.setAudience(row.getAudience());
        dto.setRecipientCount(row.getRecipientCount());
        dto.setDeviceCount(row.getDeviceCount());
        dto.setCreatedAt(row.getCreatedAt());
        userRepository
                .findById(row.getSentByUserId())
                .ifPresent(user -> dto.setSentByName(user.getName()));
        return dto;
    }
}