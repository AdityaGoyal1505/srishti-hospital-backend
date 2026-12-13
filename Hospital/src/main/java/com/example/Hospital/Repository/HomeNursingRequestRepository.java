package com.example.Hospital.Repository;

import com.example.Hospital.model.HomeNursingRequest;
import com.example.Hospital.model.enums.HomeNursingRequestStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface HomeNursingRequestRepository extends JpaRepository<HomeNursingRequest, Long> {

    @EntityGraph(attributePaths = {"service", "user"})
    List<HomeNursingRequest> findByUser_IdOrderByCreatedAtDesc(Long userId);

    @EntityGraph(attributePaths = {"service", "user"})
    Page<HomeNursingRequest> findByStatus(HomeNursingRequestStatus status, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"service", "user"})
    Page<HomeNursingRequest> findAll(Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"service", "user"})
    Optional<HomeNursingRequest> findById(Long id);
}
