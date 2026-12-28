package com.example.Hospital.Controller;

import com.example.Hospital.Config.CurrentUser;
import com.example.Hospital.DTO.NotificationResponseDTO;
import com.example.Hospital.DTO.request.BroadcastNotificationRequest;
import com.example.Hospital.DTO.response.BroadcastNotificationResponse;
import com.example.Hospital.DTO.response.NotificationBroadcastHistoryDTO;
import com.example.Hospital.Service.NotificationBroadcastService;
import com.example.Hospital.Service.NotificationHelper;
import com.example.Hospital.Service.NotificationImageStorage;
import com.example.Hospital.Service.NotificationService;
import com.example.Hospital.model.enums.NotificationBroadcastAudience;
import jakarta.validation.Valid;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final NotificationHelper notificationHelper;
    private final NotificationBroadcastService notificationBroadcastService;
    private final NotificationImageStorage notificationImageStorage;

    @GetMapping("/broadcast/history")
    @PreAuthorize(
            "hasAnyRole('ADMIN', 'RECEPTION') or hasAuthority('PERM_NOTIFICATIONS')")
    public ResponseEntity<Page<NotificationBroadcastHistoryDTO>> broadcastHistory(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return ResponseEntity.ok(notificationBroadcastService.history(pageable));
    }

    @PostMapping(
            value = "/broadcast",
            consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize(
            "hasAnyRole('ADMIN', 'RECEPTION') or hasAuthority('PERM_NOTIFICATIONS')")
    public ResponseEntity<BroadcastNotificationResponse> broadcastJson(
            @Valid @RequestBody BroadcastNotificationRequest request) {
        return executeBroadcast(
                request.getTitle(),
                request.getMessage(),
                request.getAudience(),
                null);
    }

    @PostMapping(
            value = "/broadcast",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize(
            "hasAnyRole('ADMIN', 'RECEPTION') or hasAuthority('PERM_NOTIFICATIONS')")
    public ResponseEntity<BroadcastNotificationResponse> broadcastMultipart(
            @RequestParam("title") String title,
            @RequestParam("message") String message,
            @RequestParam("audience") NotificationBroadcastAudience audience,
            @RequestParam(value = "file", required = false) MultipartFile file) {
        String imageUrl = null;
        if (file != null && !file.isEmpty()) {
            imageUrl = notificationImageStorage.publicUrl(notificationImageStorage.save(file));
        }
        return executeBroadcast(title, message, audience, imageUrl);
    }

    private ResponseEntity<BroadcastNotificationResponse> executeBroadcast(
            String title,
            String message,
            NotificationBroadcastAudience audience,
            String imageUrl) {
        NotificationHelper.BroadcastResult result =
                notificationHelper.broadcast(audience, null, title, message, imageUrl);
        notificationBroadcastService.record(
                CurrentUser.id(),
                title.trim(),
                message.trim(),
                audience,
                result.recipientCount(),
                result.deviceCount(),
                imageUrl);
        return ResponseEntity.ok(
                new BroadcastNotificationResponse(result.recipientCount(), result.deviceCount()));
    }

    @GetMapping
    public ResponseEntity<Page<NotificationResponseDTO>> list(
            @RequestParam(name = "unreadOnly", defaultValue = "false") boolean unreadOnly,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return ResponseEntity.ok(notificationService.list(CurrentUser.id(), unreadOnly, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<NotificationResponseDTO> getById(@PathVariable Long id) {
        return ResponseEntity.ok(notificationService.getById(CurrentUser.id(), id));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Long>> unreadCount() {
        return ResponseEntity.ok(Map.of("unreadCount", notificationService.countUnread(CurrentUser.id())));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<NotificationResponseDTO> markRead(@PathVariable Long id) {
        return ResponseEntity.ok(notificationService.markRead(CurrentUser.id(), id));
    }

    @PatchMapping("/read-all")
    public ResponseEntity<Void> markAllRead() {
        notificationService.markAllRead(CurrentUser.id());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        notificationService.delete(CurrentUser.id(), id);
        return ResponseEntity.noContent().build();
    }
}