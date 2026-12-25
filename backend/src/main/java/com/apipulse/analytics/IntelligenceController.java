package com.apipulse.analytics;

import com.apipulse.check.CheckRepository;
import com.apipulse.incident.IncidentRepository;
import com.apipulse.monitor.Monitor;
import com.apipulse.monitor.MonitorRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/analytics")
public class IntelligenceController {
    private final MonitorRepository monitors;
    private final CheckRepository checks;
    private final IncidentRepository incidents;

    public IntelligenceController(
            MonitorRepository monitors,
            CheckRepository checks,
            IncidentRepository incidents) {
        this.monitors = monitors;
        this.checks = checks;
        this.incidents = incidents;
    }

    @GetMapping("/intelligence")
    Map<String, Object> intelligence(Authentication authentication) {
        UUID userId = (UUID) authentication.getPrincipal();
        List<Monitor> userMonitors = monitors.findAllByUserIdOrderByCreatedAtDesc(userId);
        List<String> insights = new ArrayList<>();
        long down = 0;
        long open = 0;
        long checked = 0;
        long up = 0;
        long responseTotal = 0;
        long responseSamples = 0;
        Instant since = Instant.now().minus(Duration.ofHours(24));

        for (Monitor monitor : userMonitors) {
            var latest = checks.findTopByMonitorIdOrderByCheckedAtDesc(monitor.getId());
            if (latest.isPresent() && "DOWN".equals(latest.get().getStatus())) down++;
            if (incidents.findFirstByMonitorIdAndResolvedAtIsNullOrderByStartedAtDesc(monitor.getId()).isPresent()) open++;

            var recent = checks.findTop500ByMonitorIdOrderByCheckedAtDesc(monitor.getId()).stream()
                    .filter(check -> check.getCheckedAt().isAfter(since))
                    .toList();
            for (var check : recent) {
                checked++;
                if ("UP".equals(check.getStatus())) up++;
                responseTotal += check.getResponseTimeMs();
                responseSamples++;
            }
        }

        if (down > 0) insights.add(down + " monitor(s) are currently reporting DOWN.");
        if (open > 0) insights.add(open + " unresolved incident(s) need attention.");
        if (checked == 0) insights.add("There is not enough check history yet to calculate a 24-hour reliability trend.");
        else if (up < checked) insights.add("Some checks failed during the last 24 hours; review incident timelines for affected monitors.");
        if (insights.isEmpty()) insights.add("No active monitor failures were found in the latest recorded checks.");

        double uptime = checked == 0 ? 0 : Math.round((double) up / checked * 10000.0) / 100.0;
        long averageResponse = responseSamples == 0 ? 0 : Math.round((double) responseTotal / responseSamples);

        return Map.of(
                "status", down > 0 || open > 0 ? "ATTENTION_REQUIRED" : checked == 0 ? "INSUFFICIENT_DATA" : "HEALTHY",
                "metrics", Map.of(
                        "totalMonitors", userMonitors.size(),
                        "downMonitors", down,
                        "openIncidents", open,
                        "checks24h", checked,
                        "uptime24h", uptime,
                        "averageResponseTimeMs", averageResponse),
                "insights", insights,
                "generatedAt", Instant.now());
    }
}
