package com.apipulse.monitor;

import com.apipulse.check.MonitorCheck;
import com.apipulse.check.MonitoringService;
import com.apipulse.check.CheckRepository;
import com.apipulse.incident.IncidentRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/monitors")
public class MonitorController {
    record CreateRequest(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Size(max = 2048) String url,
            @Min(60) @Max(3600) Integer intervalSeconds,
            @Pattern(regexp = "GET|HEAD") String httpMethod,
            @Min(1) @Max(30) Integer timeoutSeconds,
            @Min(100) @Max(599) Integer expectedStatusMin,
            @Min(100) @Max(599) Integer expectedStatusMax,
            @Min(1) @Max(10) Integer failureThreshold,
            @Min(1) @Max(10) Integer recoveryThreshold) {}

    record UpdateRequest(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Size(max = 2048) String url,
            @NotNull @Min(60) @Max(3600) Integer intervalSeconds,
            boolean active,
            @Pattern(regexp = "GET|HEAD") String httpMethod,
            @Min(1) @Max(30) Integer timeoutSeconds,
            @Min(100) @Max(599) Integer expectedStatusMin,
            @Min(100) @Max(599) Integer expectedStatusMax,
            @Min(1) @Max(10) Integer failureThreshold,
            @Min(1) @Max(10) Integer recoveryThreshold) {}

    private final MonitorRepository monitors;
    private final CheckRepository checks;
    private final IncidentRepository incidents;
    private final MonitorUrlPolicy policy;
    private final MonitoringService monitoring;

    public MonitorController(
            MonitorRepository monitors,
            CheckRepository checks,
            IncidentRepository incidents,
            MonitorUrlPolicy policy,
            MonitoringService monitoring) {
        this.monitors = monitors;
        this.checks = checks;
        this.incidents = incidents;
        this.policy = policy;
        this.monitoring = monitoring;
    }

    private UUID user(Authentication authentication) {
        return (UUID) authentication.getPrincipal();
    }

    private Monitor owned(UUID id, UUID userId) {
        return monitors.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Monitor not found"));
    }

    @GetMapping
    List<?> list(Authentication authentication) {
        return monitors.findAllByUserIdOrderByCreatedAtDesc(user(authentication)).stream()
                .map(this::view)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Object create(@Valid @RequestBody CreateRequest body, Authentication authentication) {
        policy.validate(body.url());
        int expectedMin = body.expectedStatusMin() == null ? 200 : body.expectedStatusMin();
        int expectedMax = body.expectedStatusMax() == null ? 399 : body.expectedStatusMax();
        validateStatusRange(expectedMin, expectedMax);

        Monitor monitor = new Monitor(
                user(authentication),
                body.name().trim(),
                body.url().trim(),
                body.intervalSeconds() == null ? 300 : body.intervalSeconds(),
                body.httpMethod() == null ? "GET" : body.httpMethod(),
                body.timeoutSeconds() == null ? 10 : body.timeoutSeconds(),
                expectedMin,
                expectedMax,
                body.failureThreshold() == null ? 1 : body.failureThreshold(),
                body.recoveryThreshold() == null ? 1 : body.recoveryThreshold(),
                false);
        return view(monitors.save(monitor));
    }

    @GetMapping("/{id}")
    Object get(@PathVariable UUID id, Authentication authentication) {
        return view(owned(id, user(authentication)));
    }

    @PatchMapping("/{id}")
    Object update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateRequest body,
            Authentication authentication) {
        Monitor monitor = owned(id, user(authentication));
        policy.validate(body.url());
        int expectedMin = body.expectedStatusMin() == null
                ? monitor.getExpectedStatusMin() : body.expectedStatusMin();
        int expectedMax = body.expectedStatusMax() == null
                ? monitor.getExpectedStatusMax() : body.expectedStatusMax();
        validateStatusRange(expectedMin, expectedMax);

        monitor.update(body.name().trim(), body.url().trim(), body.intervalSeconds(), body.active());
        monitor.updateProbeConfiguration(
                body.httpMethod(),
                body.timeoutSeconds(),
                body.expectedStatusMin(),
                body.expectedStatusMax(),
                body.failureThreshold(),
                body.recoveryThreshold());
        return view(monitors.save(monitor));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID id, Authentication authentication) {
        monitors.delete(owned(id, user(authentication)));
    }

    @GetMapping("/{id}/checks")
    List<?> history(@PathVariable UUID id, Authentication authentication) {
        owned(id, user(authentication));
        return checks.findTop100ByMonitorIdOrderByCheckedAtDesc(id).stream()
                .map(check -> Map.of(
                        "id", check.getId(),
                        "status", check.getStatus(),
                        "httpStatus", check.getHttpStatus() == null ? 0 : check.getHttpStatus(),
                        "responseTimeMs", check.getResponseTimeMs(),
                        "errorMessage", check.getErrorMessage() == null ? "" : check.getErrorMessage(),
                        "checkedAt", check.getCheckedAt()))
                .toList();
    }

    @GetMapping("/{id}/incidents")
    List<?> incidentHistory(@PathVariable UUID id, Authentication authentication) {
        owned(id, user(authentication));
        return incidents.findTop100ByMonitorIdOrderByStartedAtDesc(id).stream()
                .map(incident -> Map.of(
                        "id", incident.getId(),
                        "startedAt", incident.getStartedAt(),
                        "resolvedAt", incident.getResolvedAt() == null ? "" : incident.getResolvedAt(),
                        "cause", incident.getCause() == null ? "" : incident.getCause()))
                .toList();
    }

    @PostMapping("/{id}/check")
    Object checkNow(@PathVariable UUID id, Authentication authentication) {
        return checkView(monitoring.runCheck(owned(id, user(authentication))));
    }

    private void validateStatusRange(int minimum, int maximum) {
        if (maximum < minimum) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "expectedStatusMax must be greater than or equal to expectedStatusMin");
        }
    }

    private Object view(Monitor monitor) {
        var latest = checks.findTopByMonitorIdOrderByCheckedAtDesc(monitor.getId());
        return Map.<String, Object>ofEntries(
                Map.entry("id", monitor.getId()),
                Map.entry("name", monitor.getName()),
                Map.entry("url", monitor.getUrl()),
                Map.entry("intervalSeconds", monitor.getIntervalSeconds()),
                Map.entry("active", monitor.isActive()),
                Map.entry("httpMethod", monitor.getHttpMethod()),
                Map.entry("timeoutSeconds", monitor.getTimeoutSeconds()),
                Map.entry("expectedStatusMin", monitor.getExpectedStatusMin()),
                Map.entry("expectedStatusMax", monitor.getExpectedStatusMax()),
                Map.entry("failureThreshold", monitor.getFailureThreshold()),
                Map.entry("recoveryThreshold", monitor.getRecoveryThreshold()),
                Map.entry("createdAt", monitor.getCreatedAt()),
                Map.entry("status", latest.map(MonitorCheck::getStatus).orElse("PENDING")),
                Map.entry("responseTimeMs", latest.map(MonitorCheck::getResponseTimeMs).orElse(0L)),
                Map.entry("lastCheckedAt", latest.map(MonitorCheck::getCheckedAt).map(Instant::toString).orElse("")));
    }

    private Object checkView(MonitorCheck check) {
        return Map.of(
                "id", check.getId(),
                "status", check.getStatus(),
                "httpStatus", check.getHttpStatus() == null ? 0 : check.getHttpStatus(),
                "responseTimeMs", check.getResponseTimeMs(),
                "errorMessage", check.getErrorMessage() == null ? "" : check.getErrorMessage(),
                "checkedAt", check.getCheckedAt());
    }
}
