package com.apipulse.common;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Lightweight liveness endpoints used by the hosting platform.
 * These endpoints intentionally do not query the database.
 */
@RestController
public class HealthController {

    @GetMapping({"/", "/healthz"})
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }
}
