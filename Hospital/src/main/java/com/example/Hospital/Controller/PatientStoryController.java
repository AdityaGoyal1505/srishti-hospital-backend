package com.example.Hospital.Controller;

import com.example.Hospital.DTO.request.PatientStoryRequest;
import com.example.Hospital.DTO.response.PatientStoryResponse;
import com.example.Hospital.Service.PatientStoryMediaStorage;
import com.example.Hospital.Service.PatientStoryService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/patient-stories")
public class PatientStoryController {

    private final PatientStoryService storyService;
    private final PatientStoryMediaStorage mediaStorage;

    public PatientStoryController(PatientStoryService storyService,
                                  PatientStoryMediaStorage mediaStorage) {
        this.storyService = storyService;
        this.mediaStorage = mediaStorage;
    }

    // Public. In display order. Only stories with consent are returned.
    @GetMapping
    public Page<PatientStoryResponse> getStories(
            @RequestParam(defaultValue = "true") boolean activeOnly,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size) {
        return storyService.list(activeOnly, departmentId, page, size);
    }

    // Public.
    @GetMapping("/{id}")
    public PatientStoryResponse getStory(@PathVariable Long id) {
        return storyService.getById(id);
    }

    @PostMapping("/media/poster")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, String> uploadPoster(@RequestParam("file") MultipartFile file) {
        String filename = mediaStorage.savePoster(file);
        return Map.of("url", mediaStorage.publicUrl(filename));
    }

    @PostMapping("/media/video")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, String> uploadVideo(@RequestParam("file") MultipartFile file) {
        String filename = mediaStorage.saveVideo(file);
        return Map.of("url", mediaStorage.publicUrl(filename));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public PatientStoryResponse createStory(@Valid @RequestBody PatientStoryRequest request) {
        return storyService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public PatientStoryResponse updateStory(@PathVariable Long id,
                                            @Valid @RequestBody PatientStoryRequest request) {
        return storyService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteStory(@PathVariable Long id) {
        storyService.delete(id);
    }
}