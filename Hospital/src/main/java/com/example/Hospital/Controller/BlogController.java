package com.example.Hospital.Controller;

import com.example.Hospital.DTO.request.CreateBlogRequest;
import com.example.Hospital.DTO.request.UpdateBlogRequest;
import com.example.Hospital.DTO.response.BlogResponse;
import com.example.Hospital.DTO.response.BlogSummaryResponse;
import com.example.Hospital.Service.BlogService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/blogs")
public class BlogController {

    private final BlogService blogService;

    public BlogController(BlogService blogService) {
        this.blogService = blogService;
    }

    // Public. Newest first, no body.
    @GetMapping
    public Page<BlogSummaryResponse> getBlogs(
            @RequestParam(defaultValue = "true") boolean activeOnly,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return blogService.list(activeOnly, category, page, size);
    }

    // Public. One article with the full body.
    @GetMapping("/{slug}")
    public BlogResponse getBlog(@PathVariable String slug) {
        return blogService.getBySlug(slug);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public BlogResponse createBlog(@Valid @RequestBody CreateBlogRequest request) {
        return blogService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public BlogResponse updateBlog(@PathVariable Long id, @Valid @RequestBody UpdateBlogRequest request) {
        return blogService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteBlog(@PathVariable Long id) {
        blogService.delete(id);
    }
}