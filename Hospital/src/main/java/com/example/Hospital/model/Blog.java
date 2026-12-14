package com.example.Hospital.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(
        name = "blogs",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_blog_slug", columnNames = "slug")
        },
        indexes = {
                @Index(name = "idx_blog_active_published", columnList = "active, published_at"),
                @Index(name = "idx_blog_category", columnList = "category")
        }
)
@Getter
@Setter
@NoArgsConstructor
public class Blog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Used in the public URL, so it is set once and never changed.
    @Column(nullable = false, updatable = false, length = 150)
    private String slug;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 500)
    private String excerpt;

    @Column(nullable = false, length = 100)
    private String category;

    @Column(name = "image_url", nullable = false, length = 500)
    private String imageUrl;

    @Column(nullable = false, length = 150)
    private String author;

    @Column(name = "published_at", nullable = false)
    private Instant publishedAt;

    @Column(name = "read_minutes")
    private Integer readMinutes;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String body;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
        if (publishedAt == null) {
            publishedAt = now;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}