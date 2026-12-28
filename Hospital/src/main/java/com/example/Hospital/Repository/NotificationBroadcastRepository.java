package com.example.Hospital.Repository;

import com.example.Hospital.model.NotificationBroadcast;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationBroadcastRepository
        extends JpaRepository<NotificationBroadcast, Long> {

    Page<NotificationBroadcast> findAllByOrderByCreatedAtDesc(Pageable pageable);
}