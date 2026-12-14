package com.example.Hospital;

import com.example.Hospital.DTO.request.CreateBlogRequest;
import com.example.Hospital.DTO.request.UpdateBlogRequest;
import com.example.Hospital.DTO.response.BlogResponse;
import com.example.Hospital.DTO.response.BlogSummaryResponse;
import com.example.Hospital.Repository.BlogRepository;
import com.example.Hospital.Service.BlogService;
import com.example.Hospital.model.Blog;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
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
class BlogServiceTest {

    @Mock
    private BlogRepository blogRepository;

    @InjectMocks
    private BlogService blogService;

    private Blog existing;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();

        existing = new Blog();
        existing.setId(12L);
        existing.setSlug("heart-checkup");
        existing.setTitle("Heart check-up");
        existing.setExcerpt("Short summary");
        existing.setCategory("Heart health");
        existing.setImageUrl("https://cdn.example.com/blogs/heart.jpg");
        existing.setAuthor("Srishti Hospital team");
        existing.setPublishedAt(Instant.parse("2026-11-18T09:00:00Z"));
        existing.setBody("First paragraph.\n\nSecond paragraph.");
        existing.setActive(true);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private CreateBlogRequest createRequest(String slug, String title, String imageUrl) {
        return new CreateBlogRequest(slug, title, "Short summary", "Heart health", imageUrl,
                "Srishti Hospital team", null, 4, "Body text", null);
    }

    @Test
    void create_withoutSlug_buildsSlugFromTitle() {
        when(blogRepository.existsBySlug("5-signs-it-is-time-for-a-heart-check-up")).thenReturn(false);
        when(blogRepository.save(any(Blog.class))).thenAnswer(returnsFirstArg());

        BlogResponse response = blogService.create(createRequest(
                null, "5 signs it is time for a heart check-up", "https://cdn.example.com/a.jpg"));

        assertThat(response.slug()).isEqualTo("5-signs-it-is-time-for-a-heart-check-up");
        assertThat(response.active()).isTrue();
        assertThat(response.publishedAt()).isNotNull();
    }

    @Test
    void create_duplicateSlug_returnsConflict() {
        when(blogRepository.existsBySlug("heart-checkup")).thenReturn(true);

        assertThatThrownBy(() -> blogService.create(createRequest(
                "heart-checkup", "Heart check-up", "https://cdn.example.com/a.jpg")))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));

        verify(blogRepository, never()).save(any(Blog.class));
    }

    @Test
    void create_imageWithoutHttps_isRejected() {
        assertThatThrownBy(() -> blogService.create(createRequest(
                "heart-checkup", "Heart check-up", "http://cdn.example.com/a.jpg")))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));

        verify(blogRepository, never()).save(any(Blog.class));
    }

    @Test
    void update_keepsTheSlug() {
        when(blogRepository.findById(12L)).thenReturn(Optional.of(existing));
        when(blogRepository.save(any(Blog.class))).thenAnswer(returnsFirstArg());

        UpdateBlogRequest request = new UpdateBlogRequest("A brand new title", "New summary",
                "Heart health", "https://cdn.example.com/new.jpg", "Dr. Rao", null, 5, "New body", false);

        BlogResponse response = blogService.update(12L, request);

        assertThat(response.slug()).isEqualTo("heart-checkup");
        assertThat(response.title()).isEqualTo("A brand new title");
        assertThat(response.active()).isFalse();
        assertThat(response.publishedAt()).isEqualTo(Instant.parse("2026-11-18T09:00:00Z"));
    }

    @Test
    void getBySlug_activeBlog_returnsBody() {
        when(blogRepository.findBySlug("heart-checkup")).thenReturn(Optional.of(existing));

        BlogResponse response = blogService.getBySlug("heart-checkup");

        assertThat(response.body()).contains("Second paragraph.");
    }

    @Test
    void getBySlug_inactiveBlog_isNotFoundForVisitors() {
        existing.setActive(false);
        when(blogRepository.findBySlug("heart-checkup")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> blogService.getBySlug("heart-checkup"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void list_visitorAskingForInactive_stillGetsActiveOnly() {
        when(blogRepository.findByActiveTrue(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(existing)));

        Page<BlogSummaryResponse> page = blogService.list(false, null, 0, 20);

        assertThat(page.getContent()).hasSize(1);
        verify(blogRepository).findByActiveTrue(any(Pageable.class));
        verify(blogRepository, never()).findAll(any(Pageable.class));
    }

    @Test
    void delete_missingBlog_isNotFound() {
        when(blogRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> blogService.delete(99L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }
}