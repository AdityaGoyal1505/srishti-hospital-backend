package com.example.Hospital.Repository;

import com.example.Hospital.model.DeviceToken;
import com.example.Hospital.model.enums.UserRole;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DeviceTokenRepository extends JpaRepository<DeviceToken, Long> {

    Optional<DeviceToken> findByToken(String token);

    List<DeviceToken> findByUserId(Long userId);

    @Query(
            """
            SELECT d FROM DeviceToken d
            INNER JOIN User u ON u.id = d.userId
            WHERE u.active = true AND u.role IN :roles
            """)
    List<DeviceToken> findAllByActiveRoleIn(@Param("roles") Collection<UserRole> roles);
}
