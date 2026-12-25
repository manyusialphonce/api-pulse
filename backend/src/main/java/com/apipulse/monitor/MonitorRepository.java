package com.apipulse.monitor;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface MonitorRepository extends JpaRepository<Monitor, UUID> {
    List<Monitor> findAllByUserIdOrderByCreatedAtDesc(UUID userId);
    Optional<Monitor> findByIdAndUserId(UUID id, UUID userId);
    List<Monitor> findAllByActiveTrue();
    List<Monitor> findAllByActiveTrueAndTestDataFalse();

    @Modifying
    @Transactional
    @Query("""
            update Monitor m
            set m.lockedUntil = :leaseUntil
            where m.id = :id
              and (m.lockedUntil is null or m.lockedUntil <= :now)
            """)
    int acquireLease(
            @Param("id") UUID id,
            @Param("now") Instant now,
            @Param("leaseUntil") Instant leaseUntil);

    @Modifying
    @Transactional
    @Query("update Monitor m set m.lockedUntil = null where m.id = :id")
    int releaseLease(@Param("id") UUID id);
}
