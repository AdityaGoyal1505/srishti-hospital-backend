package com.example.Hospital.Controller;

import com.example.Hospital.Service.NotificationImageStorage;
import java.util.concurrent.TimeUnit;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/uploads/notifications")
public class NotificationImageController {

    private final NotificationImageStorage imageStorage;

    public NotificationImageController(NotificationImageStorage imageStorage) {
        this.imageStorage = imageStorage;
    }

    @GetMapping("/{filename}")
    public ResponseEntity<Resource> getImage(@PathVariable String filename) {
        Resource resource = imageStorage.load(filename);
        String lower = filename.toLowerCase();
        MediaType type =
                lower.endsWith(".png")
                        ? MediaType.IMAGE_PNG
                        : lower.endsWith(".webp")
                                ? MediaType.parseMediaType("image/webp")
                                : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok()
                .contentType(type)
                .header("X-Content-Type-Options", "nosniff")
                .cacheControl(CacheControl.maxAge(30, TimeUnit.DAYS).cachePublic())
                .body(resource);
    }
}