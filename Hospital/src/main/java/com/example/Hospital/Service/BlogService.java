package com.example.Hospital.Service;

import com.example.Hospital.Config.CurrentUser;
import com.example.Hospital.DTO.request.CreateBlogRequest;
import com.example.Hospital.DTO.request.UpdateBlogRequest;
import com.example.Hospital.DTO.response.BlogResponse;
import com.example.Hospital.DTO.response.BlogSummaryResponse;
import com.example.Hospital.Repository.BlogRepository;
import com.example.Hospital.model.Blog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.text.Normalizer;
import java.time.Instant;
import java.util.Locale;

@Service
public class BlogService {

    private static final int MAX_SLUG_LENGTH = 150;
    private static final int MAX_PAGE_SIZE = 100;

    private final BlogRepository blogRepository;

    public BlogService(BlogRepository blogRepository) {
        this.blogRepository = blogRepository;
    }

    /**
     * Newest first. Visitors only ever get active blogs; activeOnly=false
     * is honoured only for an admin.
     */
    @Transactional(readOnly = true)
    public Page<BlogSummaryResponse> list(boolean activeOnly, String category, int page, int size) {
        boolean onlyActive = activeOnly || !CurrentUser.hasRole("ADMIN");
        String cleanCategory = clean(category);

        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Order.desc("publishedAt"), Sort.Order.desc("id")));

        Page<Blog> result;
        if (onlyActive) {
            result = cleanCategory == null
                    ? blogRepository.findByActiveTrue(pageable)
                    : blogRepository.findByActiveTrueAndCategoryIgnoreCase(cleanCategory, pageable);
        } else {
            result = cleanCategory == null
                    ? blogRepository.findAll(pageable)
                    : blogRepository.findByCategoryIgnoreCase(cleanCategory, pageable);
        }
        return result.map(this::toSummary);
    }

    @Transactional(readOnly = true)
    public BlogResponse getBySlug(String slug) {
        Blog blog = blogRepository.findBySlug(slug.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> notFound());

        // A visitor must not see an inactive blog, so it looks like it does not exist.
        if (!blog.isActive() && !CurrentUser.hasRole("ADMIN")) {
            throw notFound();
        }
        return toResponse(blog);
    }

    @Transactional
    public BlogResponse create(CreateBlogRequest request) {
        String title = request.title().trim();
        String slug = resolveSlug(request.slug(), title);

        if (blogRepository.existsBySlug(slug)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A blog with slug '" + slug + "' already exists");
        }

        Blog blog = new Blog();
        blog.setSlug(slug);
        applyFields(blog, title, request.excerpt(), request.category(), request.imageUrl(),
                request.author(), request.readMinutes(), request.body());
        blog.setPublishedAt(request.publishedAt() != null ? request.publishedAt() : Instant.now());
        blog.setActive(request.active() == null || request.active());

        return toResponse(blogRepository.save(blog));
    }

    @Transactional
    public BlogResponse update(Long id, UpdateBlogRequest request) {
        Blog blog = blogRepository.findById(id).orElseThrow(() -> notFound());

        applyFields(blog, request.title().trim(), request.excerpt(), request.category(),
                request.imageUrl(), request.author(), request.readMinutes(), request.body());
        if (request.publishedAt() != null) {
            blog.setPublishedAt(request.publishedAt());
        }
        if (request.active() != null) {
            blog.setActive(request.active());
        }

        return toResponse(blogRepository.save(blog));
    }

    @Transactional
    public void delete(Long id) {
        Blog blog = blogRepository.findById(id).orElseThrow(() -> notFound());
        blogRepository.delete(blog);
    }

    private void applyFields(Blog blog, String title, String excerpt, String category, String imageUrl,
                             String author, Integer readMinutes, String body) {
        blog.setTitle(title);
        blog.setExcerpt(excerpt.trim());
        blog.setCategory(category.trim());
        blog.setImageUrl(ContentUrlValidator.requireHttpsUrl(imageUrl, "Image URL"));
        blog.setAuthor(author.trim());
        blog.setReadMinutes(readMinutes);
        blog.setBody(body.trim());
    }

    private String resolveSlug(String requested, String title) {
        if (requested != null && !requested.isBlank()) {
            return requested.trim();
        }
        String generated = slugify(title);
        if (generated.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Could not make a slug from the title. Please send a slug");
        }
        return generated;
    }

    static String slugify(String text) {
        String plain = Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        String slug = plain.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (slug.length() > MAX_SLUG_LENGTH) {
            slug = slug.substring(0, MAX_SLUG_LENGTH).replaceAll("-+$", "");
        }
        return slug;
    }

    private static String clean(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Blog not found");
    }

    private BlogSummaryResponse toSummary(Blog blog) {
        return new BlogSummaryResponse(
                blog.getId(),
                blog.getSlug(),
                blog.getTitle(),
                blog.getExcerpt(),
                blog.getCategory(),
                blog.getImageUrl(),
                blog.getAuthor(),
                blog.getPublishedAt(),
                blog.getReadMinutes(),
                blog.isActive());
    }

    private BlogResponse toResponse(Blog blog) {
        return new BlogResponse(
                blog.getId(),
                blog.getSlug(),
                blog.getTitle(),
                blog.getExcerpt(),
                blog.getCategory(),
                blog.getImageUrl(),
                blog.getAuthor(),
                blog.getPublishedAt(),
                blog.getReadMinutes(),
                blog.getBody(),
                blog.isActive());
    }
}