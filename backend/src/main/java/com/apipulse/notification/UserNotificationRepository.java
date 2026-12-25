package com.apipulse.notification;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserNotificationRepository extends JpaRepository<UserNotification, UUID> {
    List<UserNotification> findTop100ByUserIdOrderByCreatedAtDesc(UUID userId);
    Optional<UserNotification> findByIdAndUserId(UUID id, UUID userId);
    long countByUserIdAndReadAtIsNull(UUID userId);
}
