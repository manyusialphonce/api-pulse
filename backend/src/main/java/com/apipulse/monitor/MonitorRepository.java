package com.apipulse.monitor;
import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface MonitorRepository extends JpaRepository<Monitor,UUID>{ List<Monitor> findAllByUserIdOrderByCreatedAtDesc(UUID userId); Optional<Monitor> findByIdAndUserId(UUID id,UUID userId); List<Monitor> findAllByActiveTrue(); }
