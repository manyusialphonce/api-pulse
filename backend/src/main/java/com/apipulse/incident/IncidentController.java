package com.apipulse.incident;

import com.apipulse.monitor.Monitor;
import com.apipulse.monitor.MonitorRepository;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/incidents")
public class IncidentController {
    private final IncidentRepository incidents;
    private final IncidentEventRepository events;
    private final MonitorRepository monitors;

    public IncidentController(
            IncidentRepository incidents,
            IncidentEventRepository events,
            MonitorRepository monitors) {
        this.incidents = incidents;
        this.events = events;
        this.monitors = monitors;
    }

    @GetMapping("/{id}")
    Map<String, Object> get(@PathVariable UUID id, Authentication authentication) {
        UUID userId = (UUID) authentication.getPrincipal();
        Incident incident = incidents.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Incident not found"));
        Monitor monitor = monitors.findByIdAndUserId(incident.getMonitorId(), userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Incident not found"));

        var timeline = events.findByIncidentIdOrderByCreatedAtAsc(id).stream()
                .map(event -> Map.of(
                        "id", event.getId(),
                        "type", event.getEventType(),
                        "message", event.getMessage(),
                        "createdAt", event.getCreatedAt()))
                .toList();

        return Map.of(
                "id", incident.getId(),
                "monitorId", monitor.getId(),
                "monitorName", monitor.getName(),
                "startedAt", incident.getStartedAt(),
                "resolvedAt", incident.getResolvedAt() == null ? "" : incident.getResolvedAt(),
                "cause", incident.getCause() == null ? "" : incident.getCause(),
                "timeline", timeline);
    }
}
