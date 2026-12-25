package com.apipulse.check;

import com.apipulse.incident.Incident;
import com.apipulse.incident.IncidentEvent;
import com.apipulse.incident.IncidentEventRepository;
import com.apipulse.incident.IncidentRepository;
import com.apipulse.monitor.Monitor;
import com.apipulse.monitor.MonitorRepository;
import com.apipulse.monitor.MonitorUrlPolicy;
import com.apipulse.notification.UserNotification;
import com.apipulse.notification.UserNotificationRepository;
import com.apipulse.preferences.UserPreference;
import com.apipulse.preferences.UserPreferenceRepository;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MonitoringService {
    private final MonitorRepository monitors;
    private final CheckRepository checks;
    private final IncidentRepository incidents;
    private final IncidentEventRepository incidentEvents;
    private final UserNotificationRepository notifications;
    private final UserPreferenceRepository preferences;
    private final MonitorUrlPolicy urlPolicy;
    private final TransactionTemplate transactionTemplate;
    private final long defaultTimeoutSeconds;

    public MonitoringService(
            MonitorRepository monitors,
            CheckRepository checks,
            IncidentRepository incidents,
            IncidentEventRepository incidentEvents,
            UserNotificationRepository notifications,
            UserPreferenceRepository preferences,
            MonitorUrlPolicy urlPolicy,
            PlatformTransactionManager transactionManager,
            @Value("${app.monitoring.request-timeout-seconds:10}") long defaultTimeoutSeconds) {
        this.monitors = monitors;
        this.checks = checks;
        this.incidents = incidents;
        this.incidentEvents = incidentEvents;
        this.notifications = notifications;
        this.preferences = preferences;
        this.urlPolicy = urlPolicy;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.defaultTimeoutSeconds = defaultTimeoutSeconds;
    }

    @Scheduled(
            initialDelayString = "${app.monitoring.initial-delay-ms:60000}",
            fixedDelayString = "${app.monitoring.scheduler-delay-ms:15000}")
    public void runDueChecks() {
        Instant now = Instant.now();
        for (Monitor candidate : monitors.findAllByActiveTrueAndTestDataFalse()) {
            var last = checks.findTopByMonitorIdOrderByCheckedAtDesc(candidate.getId());
            boolean due = last.isEmpty()
                    || !last.get().getCheckedAt().plusSeconds(candidate.getIntervalSeconds()).isAfter(now);
            if (!due) continue;

            Instant leaseTime = Instant.now();
            Instant leaseUntil = leaseTime.plusSeconds(candidate.getTimeoutSeconds() + 30L);
            if (monitors.acquireLease(candidate.getId(), leaseTime, leaseUntil) != 1) continue;

            try {
                monitors.findById(candidate.getId())
                        .filter(Monitor::isActive)
                        .filter(monitor -> !monitor.isTestData())
                        .ifPresent(this::performCheck);
            } catch (RuntimeException ignored) {
                // One monitor failure must not terminate the scheduler loop for other monitors.
            } finally {
                monitors.releaseLease(candidate.getId());
            }
        }
    }

    public MonitorCheck runCheck(Monitor candidate) {
        Instant now = Instant.now();
        Instant leaseUntil = now.plusSeconds(candidate.getTimeoutSeconds() + 30L);
        if (monitors.acquireLease(candidate.getId(), now, leaseUntil) != 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A check is already running for this monitor");
        }
        try {
            Monitor fresh = monitors.findById(candidate.getId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Monitor not found"));
            return performCheck(fresh);
        } finally {
            monitors.releaseLease(candidate.getId());
        }
    }

    private MonitorCheck performCheck(Monitor monitor) {
        long start = System.nanoTime();
        Integer status = null;
        String error = null;
        String result = "DOWN";

        try {
            URI uri = urlPolicy.validate(monitor.getUrl());
            RestClient client = RestClient.builder()
                    .requestFactory(requestFactory(monitor.getTimeoutSeconds()))
                    .build();
            HttpMethod method = HttpMethod.valueOf(monitor.getHttpMethod());
            status = client.method(method)
                    .uri(uri)
                    .header("User-Agent", "API-PULSE-Monitor/0.1")
                    .exchange((request, response) -> response.getStatusCode().value());

            boolean expected = status >= monitor.getExpectedStatusMin()
                    && status <= monitor.getExpectedStatusMax();
            result = expected ? "UP" : "DOWN";
            if (!expected) error = "HTTP status " + status + " outside expected range "
                    + monitor.getExpectedStatusMin() + "-" + monitor.getExpectedStatusMax();
        } catch (Exception exception) {
            String message = exception.getMessage();
            error = message == null ? "Request failed" : message.substring(0, Math.min(280, message.length()));
        }

        long elapsed = Math.max(0, (System.nanoTime() - start) / 1_000_000);
        String finalResult = result;
        Integer finalStatus = status;
        String finalError = error;

        return transactionTemplate.execute(transaction -> {
            MonitorCheck check = checks.save(
                    new MonitorCheck(monitor.getId(), finalResult, finalStatus, elapsed, finalError));
            monitor.recordResult(finalResult);
            monitors.save(monitor);

            if ("DOWN".equals(finalResult) && monitor.failureThresholdReached()) {
                openIncidentIfNeeded(monitor, finalError);
            } else if ("UP".equals(finalResult) && monitor.recoveryThresholdReached()) {
                resolveIncidentIfNeeded(monitor);
            }
            return check;
        });
    }

    private org.springframework.http.client.ClientHttpRequestFactory requestFactory(long timeoutSeconds) {
        var factory = new org.springframework.http.client.SimpleClientHttpRequestFactory() {
            @Override
            protected void prepareConnection(java.net.HttpURLConnection connection, String method)
                    throws java.io.IOException {
                super.prepareConnection(connection, method);
                connection.setInstanceFollowRedirects(false);
            }
        };
        factory.setConnectTimeout(Duration.ofSeconds(timeoutSeconds));
        factory.setReadTimeout(Duration.ofSeconds(timeoutSeconds));
        return factory;
    }

    private void openIncidentIfNeeded(Monitor monitor, String cause) {
        var existing = incidents.findFirstByMonitorIdAndResolvedAtIsNullOrderByStartedAtDesc(monitor.getId());
        if (existing.isPresent()) return;

        Incident incident = incidents.save(new Incident(monitor.getId(), cause));
        incidentEvents.save(new IncidentEvent(
                incident.getId(), "OPENED", "Incident opened: " + safeMessage(cause)));
        UserPreference preference = preferences.findById(monitor.getUserId()).orElse(null);
        if (preference == null || preference.isIncidentNotifications()) {
            notifications.save(new UserNotification(
                    monitor.getUserId(),
                    "INCIDENT_OPENED",
                    "Monitor is down",
                    monitor.getName() + " is reporting DOWN: " + safeMessage(cause)));
        }
    }

    private void resolveIncidentIfNeeded(Monitor monitor) {
        incidents.findFirstByMonitorIdAndResolvedAtIsNullOrderByStartedAtDesc(monitor.getId())
                .ifPresent(incident -> {
                    incident.resolve();
                    incidents.save(incident);
                    incidentEvents.save(new IncidentEvent(
                            incident.getId(), "RECOVERED", "Monitor recovered and is reporting UP."));
                    UserPreference preference = preferences.findById(monitor.getUserId()).orElse(null);
                    if (preference == null || preference.isRecoveryNotifications()) {
                        notifications.save(new UserNotification(
                                monitor.getUserId(),
                                "INCIDENT_RECOVERED",
                                "Monitor recovered",
                                monitor.getName() + " is reporting UP again."));
                    }
                });
    }

    private String safeMessage(String message) {
        if (message == null || message.isBlank()) return "The health check failed.";
        return message.substring(0, Math.min(240, message.length()));
    }
}
