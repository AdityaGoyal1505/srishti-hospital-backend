package com.example.Hospital.Controller;

import com.example.Hospital.Service.PatientStoryMediaStorage;
import java.util.Locale;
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
@RequestMapping("/api/uploads/patient-stories")
public class PatientStoryMediaController {

    private final PatientStoryMediaStorage mediaStorage;

    public PatientStoryMediaController(PatientStoryMediaStorage mediaStorage) {
        this.mediaStorage = mediaStorage;
    }

    @GetMapping("/{filename}")
    public ResponseEntity<Resource> getMedia(@PathVariable String filename) {
        Resource resource = mediaStorage.load(filename);
        String lower = filename.toLowerCase(Locale.ROOT);
        MediaType type;
        if (lower.endsWith(".mp4")) {
            type = MediaType.parseMediaType("video/mp4");
        } else if (lower.endsWith(".png")) {
            type = MediaType.IMAGE_PNG;
        } else if (lower.endsWith(".webp")) {
            type = MediaType.parseMediaType("image/webp");
        } else {
            type = MediaType.IMAGE_JPEG;
        }
        return ResponseEntity.ok()
                .contentType(type)
                .header("X-Content-Type-Options", "nosniff")
                .cacheControl(CacheControl.maxAge(30, TimeUnit.DAYS).cachePublic())
                .body(resource);
    }
}