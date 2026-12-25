package com.example.Hospital.Repository;

import com.example.Hospital.model.User;
import com.example.Hospital.model.enums.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    Optional<User> findByPhone(String phone);

    boolean existsByPhone(String phone);

    Optional<User> findByEmail(String email);

    List<User> findByRoleInAndActiveTrue(Collection<UserRole> roles);

    List<User> findByGuardian_IdAndActiveTrueOrderByCreatedAtAsc(Long guardianId);

    long countByGuardian_IdAndActiveTrue(Long guardianId);

    Optional<User> findByIdAndGuardian_Id(Long id, Long guardianId);
}