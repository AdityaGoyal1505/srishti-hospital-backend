package com.example.Hospital.Repository;

import com.example.Hospital.model.Blog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BlogRepository extends JpaRepository<Blog, Long> {

    Page<Blog> findByActiveTrue(Pageable pageable);

    Page<Blog> findByActiveTrueAndCategoryIgnoreCase(String category, Pageable pageable);

    Page<Blog> findByCategoryIgnoreCase(String category, Pageable pageable);

    Optional<Blog> findBySlug(String slug);

    boolean existsBySlug(String slug);
}