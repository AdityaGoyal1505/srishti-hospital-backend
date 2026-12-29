package com.example.Hospital;

import com.example.Hospital.DTO.request.PatientStoryRequest;
import com.example.Hospital.DTO.response.PatientStoryResponse;
import com.example.Hospital.Repository.DepartmentRepository;
import com.example.Hospital.Repository.PatientStoryRepository;
import com.example.Hospital.Service.PatientStoryService;
import com.example.Hospital.model.Department;
import com.example.Hospital.model.PatientStory;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PatientStoryServiceTest {

    private static final String POSTER = "https://cdn.example.com/stories/meera-poster.jpg";
    private static final String VIDEO = "https://www.youtube.com/watch?v=XXXXXXXXXXX";

    @Mock
    private PatientStoryRepository storyRepository;

    @Mock
    private DepartmentRepository departmentRepository;

    private PatientStoryService storyService;

    private static final String MEDIA_BASE = "https://api.example.com/api/uploads/patient-stories";

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        storyService = new PatientStoryService(storyRepository, departmentRepository, MEDIA_BASE);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private PatientStoryRequest request(Long departmentId, String departmentName, String videoUrl,
                                        boolean consent, Boolean active) {
        return new PatientStoryRequest("Meera S.", "Knee replacement", departmentId, departmentName,
                "The team explained every step.", POSTER, videoUrl, 134, consent, 1, active, null);
    }

    private PatientStory existingStory(boolean consent, boolean active) {
        PatientStory story = new PatientStory();
        story.setId(3L);
        story.setPatientName("Meera S.");
        story.setTreatment("Knee replacement");
        story.setDepartmentName("Orthopaedics");
        story.setQuote("The team explained every step.");
        story.setPosterUrl(POSTER);
        story.setVideoUrl(VIDEO);
        story.setConsentGiven(consent);
        story.setActive(active);
        story.setPublishedAt(Instant.parse("2026-11-20T09:00:00Z"));
        return story;
    }

    @Test
    void create_withConsent_andFreeTextDepartment_succeeds() {
        when(storyRepository.save(any(PatientStory.class))).thenAnswer(returnsFirstArg());

        PatientStoryResponse response = storyService.create(
                request(null, "International patients", VIDEO, true, true));

        assertThat(response.departmentName()).isEqualTo("International patients");
        assertThat(response.departmentId()).isNull();
        assertThat(response.active()).isTrue();
        assertThat(response.consentGiven()).isTrue();
    }

    @Test
    void create_withDepartmentId_usesDepartmentNameWhenNoNameSent() {
        Department department = new Department();
        department.setId(4L);
        department.setName("ORTHOPAEDICS");
        when(departmentRepository.findById(4L)).thenReturn(Optional.of(department));
        when(storyRepository.save(any(PatientStory.class))).thenAnswer(returnsFirstArg());

        PatientStoryResponse response = storyService.create(request(4L, null, VIDEO, true, true));

        assertThat(response.departmentId()).isEqualTo(4L);
        assertThat(response.departmentName()).isEqualTo("Orthopaedics");
    }

    @Test
    void create_withoutDepartmentIdOrName_isRejected() {
        assertThatThrownBy(() -> storyService.create(request(null, null, VIDEO, true, true)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void create_activeWithoutConsent_isRejected() {
        assertThatThrownBy(() -> storyService.create(
                request(null, "Orthopaedics", VIDEO, false, true)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));

        verify(storyRepository, never()).save(any(PatientStory.class));
    }

    @Test
    void create_withoutActiveFlag_startsInactive() {
        when(storyRepository.save(any(PatientStory.class))).thenAnswer(returnsFirstArg());

        PatientStoryResponse response = storyService.create(
                request(null, "Orthopaedics", VIDEO, true, null));

        assertThat(response.active()).isFalse();
    }

    @Test
    void create_videoThatIsNotYoutubeOrMp4_isRejected() {
        assertThatThrownBy(() -> storyService.create(
                request(null, "Orthopaedics", "https://example.com/watch-this", true, true)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void create_mp4Video_isAccepted() {
        when(storyRepository.save(any(PatientStory.class))).thenAnswer(returnsFirstArg());

        PatientStoryResponse response = storyService.create(request(
                null, "Orthopaedics", "https://cdn.example.com/videos/meera.mp4", true, true));

        assertThat(response.videoUrl()).endsWith("meera.mp4");
    }

    @Test
    void create_hostedUploadVideo_isAccepted() {
        when(storyRepository.save(any(PatientStory.class))).thenAnswer(returnsFirstArg());

        String video = MEDIA_BASE + "/story-video-abc.mp4";
        String poster = MEDIA_BASE + "/story-poster-abc.jpg";
        PatientStoryRequest body = new PatientStoryRequest("Meera S.", "Knee replacement", null,
                "Orthopaedics", "Quote.", poster, video, 60, true, 1, true, null);

        PatientStoryResponse response = storyService.create(body);

        assertThat(response.videoUrl()).isEqualTo(video);
        assertThat(response.posterUrl()).isEqualTo(poster);
    }

    @Test
    void update_withdrawingConsent_switchesTheStoryOff() {
        PatientStory story = existingStory(true, true);
        when(storyRepository.findById(3L)).thenReturn(Optional.of(story));
        when(storyRepository.save(any(PatientStory.class))).thenAnswer(returnsFirstArg());

        PatientStoryResponse response = storyService.update(3L,
                request(null, "Orthopaedics", VIDEO, false, null));

        assertThat(response.consentGiven()).isFalse();
        assertThat(response.active()).isFalse();
    }

    @Test
    void update_consentFalseButActiveTrue_isRejected() {
        PatientStory story = existingStory(true, true);
        when(storyRepository.findById(3L)).thenReturn(Optional.of(story));

        assertThatThrownBy(() -> storyService.update(3L,
                request(null, "Orthopaedics", VIDEO, false, true)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void getById_withoutConsent_isNotFoundForVisitors() {
        when(storyRepository.findById(3L)).thenReturn(Optional.of(existingStory(false, true)));

        assertThatThrownBy(() -> storyService.getById(3L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void list_visitor_onlyGetsActiveStoriesWithConsent() {
        when(storyRepository.findByActiveTrueAndConsentGivenTrue(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(existingStory(true, true))));

        var page = storyService.list(false, null, 0, 100);

        assertThat(page.getContent()).hasSize(1);
        verify(storyRepository).findByActiveTrueAndConsentGivenTrue(any(Pageable.class));
        verify(storyRepository, never()).findAll(any(Pageable.class));
    }
}