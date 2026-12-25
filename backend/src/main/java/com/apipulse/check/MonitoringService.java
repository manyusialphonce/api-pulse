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
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClient;

@Service
public class MonitoringService {
    private final MonitorRepository monitors;
    private final CheckRepository checks;
    private final IncidentRepository incidents;
    private final IncidentEventRepository incidentEvents;
    private final UserNotificationRepository notifications;
    private final UserPreferenceRepository preferences;
    private final MonitorUrlPolicy urlPolicy;
    private final RestClient client;
    private final long timeoutSeconds;
    private final TransactionTemplate transactionTemplate;

    public MonitoringService(
            MonitorRepository monitors,
            CheckRepository checks,
            IncidentRepository incidents,
            IncidentEventRepository incidentEvents,
            UserNotificationRepository notifications,
            UserPreferenceRepository preferences,
            MonitorUrlPolicy urlPolicy,
            PlatformTransactionManager transactionManager,
            @Value("${app.monitoring.request-timeout-seconds:10}") long timeoutSeconds) {
        this.monitors = monitors;
        this.checks = checks;
        this.incidents = incidents;
        this.incidentEvents = incidentEvents;
        this.notifications = notifications;
        this.preferences = preferences;
        this.urlPolicy = urlPolicy;
        this.timeoutSeconds = timeoutSeconds;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.client = RestClient.builder().requestFactory(factory()).build();
    }

    private org.springframework.http.client.ClientHttpRequestFactory factory() {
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

    @Scheduled(
            initialDelayString = "${app.monitoring.initial-delay-ms:60000}",
            fixedDelayString = "${app.monitoring.scheduler-delay-ms:15000}")
    public void runDueChecks() {
        Instant now = Instant.now();
        for (Monitor monitor : monitors.findAllByActiveTrue()) {
            var last = checks.findTopByMonitorIdOrderByCheckedAtDesc(monitor.getId());
            if (last.isEmpty()
                    || last.get().getCheckedAt().plusSeconds(monitor.getIntervalSeconds()).isBefore(now)) {
                runCheck(monitor);
            }
        }
    }

    public MonitorCheck runCheck(Monitor monitor) {
        long start = System.nanoTime();
        Integer status = null;
        String error = null;
        String result = "DOWN";

        try {
            URI uri = urlPolicy.validate(monitor.getUrl());
            status = client.get()
                    .uri(uri)
                    .header("User-Agent", "API-PULSE-Monitor/0.1")
                    .exchange((request, response) -> response.getStatusCode().value());
            result = status >= 200 && status < 400 ? "UP" : "DOWN";
            if ("DOWN".equals(result)) error = "HTTP status " + status;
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

            if ("DOWN".equals(finalResult)) {
                openIncidentIfNeeded(monitor, finalError);
            } else {
                resolveIncidentIfNeeded(monitor);
            }
            return check;
        });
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
