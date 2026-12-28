package com.example.Hospital.Service;

import com.example.Hospital.Config.CurrentUser;
import com.example.Hospital.DTO.request.PatientStoryRequest;
import com.example.Hospital.DTO.response.PatientStoryResponse;
import com.example.Hospital.Repository.DepartmentRepository;
import com.example.Hospital.Repository.PatientStoryRepository;
import com.example.Hospital.model.Department;
import com.example.Hospital.model.PatientStory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Locale;

@Service
public class PatientStoryService {

    private static final int MAX_PAGE_SIZE = 100;

    private final PatientStoryRepository storyRepository;
    private final DepartmentRepository departmentRepository;
    private final String patientStoryMediaBaseUrl;

    public PatientStoryService(PatientStoryRepository storyRepository,
                               DepartmentRepository departmentRepository,
                               @Value("${patient.story.media.base-url}") String patientStoryMediaBaseUrl) {
        this.storyRepository = storyRepository;
        this.departmentRepository = departmentRepository;
        this.patientStoryMediaBaseUrl = patientStoryMediaBaseUrl == null
                ? ""
                : (patientStoryMediaBaseUrl.endsWith("/")
                        ? patientStoryMediaBaseUrl.substring(0, patientStoryMediaBaseUrl.length() - 1)
                        : patientStoryMediaBaseUrl);
    }

    /**
     * In display order. Visitors only get stories that are active AND have consent;
     * activeOnly=false is honoured only for an admin.
     */
    @Transactional(readOnly = true)
    public Page<PatientStoryResponse> list(boolean activeOnly, Long departmentId, int page, int size) {
        boolean onlyActive = activeOnly || !CurrentUser.hasRole("ADMIN");

        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Order.asc("displayOrder"), Sort.Order.asc("id")));

        Page<PatientStory> result;
        if (onlyActive) {
            result = departmentId == null
                    ? storyRepository.findByActiveTrueAndConsentGivenTrue(pageable)
                    : storyRepository.findByActiveTrueAndConsentGivenTrueAndDepartment_Id(departmentId, pageable);
        } else {
            result = departmentId == null
                    ? storyRepository.findAll(pageable)
                    : storyRepository.findByDepartment_Id(departmentId, pageable);
        }
        return result.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public PatientStoryResponse getById(Long id) {
        PatientStory story = storyRepository.findById(id).orElseThrow(() -> notFound());

        boolean visible = story.isActive() && story.isConsentGiven();
        if (!visible && !CurrentUser.hasRole("ADMIN")) {
            throw notFound();
        }
        return toResponse(story);
    }

    @Transactional
    public PatientStoryResponse create(PatientStoryRequest request) {
        PatientStory story = new PatientStory();
        applyFields(story, request, true);
        story.setPublishedAt(request.publishedAt() != null ? request.publishedAt() : Instant.now());
        return toResponse(storyRepository.save(story));
    }

    @Transactional
    public PatientStoryResponse update(Long id, PatientStoryRequest request) {
        PatientStory story = storyRepository.findById(id).orElseThrow(() -> notFound());

        applyFields(story, request, false);
        if (request.publishedAt() != null) {
            story.setPublishedAt(request.publishedAt());
        }
        return toResponse(storyRepository.save(story));
    }

    @Transactional
    public void delete(Long id) {
        PatientStory story = storyRepository.findById(id).orElseThrow(() -> notFound());
        storyRepository.delete(story);
    }

    private void applyFields(PatientStory story, PatientStoryRequest request, boolean creating) {
        // Links first, so a bad link fails before anything is changed.
        String posterUrl = ContentUrlValidator.requirePosterUrl(
                request.posterUrl(), "Poster URL", patientStoryMediaBaseUrl);
        String videoUrl = ContentUrlValidator.requireVideoUrl(
                request.videoUrl(), "Video URL", patientStoryMediaBaseUrl);

        Department department = null;
        if (request.departmentId() != null) {
            department = departmentRepository.findById(request.departmentId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found"));
        }
        String departmentName = resolveDepartmentName(request.departmentName(), department);

        // Consent rule: a story can only be active when the patient has given consent.
        boolean consent = request.consentGiven();
        boolean active;
        if (request.active() != null) {
            active = request.active();
        } else {
            active = !creating && story.isActive();
        }
        if (active && !consent) {
            if (request.active() != null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Consent must be given before a story can be active");
            }
            // Consent was withdrawn, so the story is switched off.
            active = false;
        }

        story.setPatientName(request.patientName().trim());
        story.setTreatment(request.treatment().trim());
        story.setDepartment(department);
        story.setDepartmentName(departmentName);
        story.setQuote(request.quote().trim());
        story.setPosterUrl(posterUrl);
        story.setVideoUrl(videoUrl);
        story.setDurationSeconds(request.durationSeconds());
        story.setConsentGiven(consent);
        story.setDisplayOrder(request.displayOrder());
        story.setActive(active);
    }

    private String resolveDepartmentName(String requested, Department department) {
        if (requested != null && !requested.isBlank()) {
            return requested.trim();
        }
        if (department != null) {
            String raw = department.getName();
            // Old style names like ORTHOPAEDICS become "Orthopaedics"
            if (raw.matches("[A-Z_]+")) {
                String text = raw.replace('_', ' ').toLowerCase(Locale.ROOT);
                return Character.toUpperCase(text.charAt(0)) + text.substring(1);
            }
            // Any other name is shown exactly as typed
            return raw;
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Department name is required when no department is selected");
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient story not found");
    }

    private PatientStoryResponse toResponse(PatientStory story) {
        return new PatientStoryResponse(
                story.getId(),
                story.getPatientName(),
                story.getTreatment(),
                story.getDepartment() == null ? null : story.getDepartment().getId(),
                story.getDepartmentName(),
                story.getQuote(),
                story.getPosterUrl(),
                story.getVideoUrl(),
                story.getDurationSeconds(),
                story.isConsentGiven(),
                story.getDisplayOrder(),
                story.isActive(),
                story.getPublishedAt());
    }
}