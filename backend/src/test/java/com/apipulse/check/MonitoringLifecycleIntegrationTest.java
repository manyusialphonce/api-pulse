package com.apipulse.check;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.apipulse.auth.AppUser;
import com.apipulse.auth.UserRepository;
import com.apipulse.incident.IncidentEventRepository;
import com.apipulse.incident.IncidentRepository;
import com.apipulse.monitor.Monitor;
import com.apipulse.monitor.MonitorRepository;
import com.apipulse.monitor.MonitorUrlPolicy;
import com.apipulse.notification.UserNotificationRepository;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URI;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

@SpringBootTest
class MonitoringLifecycleIntegrationTest {
    @Autowired private MonitoringService monitoring;
    @Autowired private UserRepository users;
    @Autowired private MonitorRepository monitors;
    @Autowired private IncidentRepository incidents;
    @Autowired private IncidentEventRepository events;
    @Autowired private UserNotificationRepository notifications;

    @MockBean private MonitorUrlPolicy urlPolicy;

    private HttpServer server;
    private final AtomicInteger responseCode = new AtomicInteger(503);

    @BeforeEach
    void startControlledHttpServer() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/health", exchange -> {
            exchange.sendResponseHeaders(responseCode.get(), -1);
            exchange.close();
        });
        server.start();
        URI controlledUri = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/health");
        when(urlPolicy.validate(anyString())).thenReturn(controlledUri);
    }

    @AfterEach
    void stopControlledHttpServer() {
        if (server != null) server.stop(0);
    }

    @Test
    void opensAndRecoversIncidentOnlyAfterConfiguredThresholds() {
        String email = "monitor-lifecycle-" + UUID.randomUUID() + "@example.test";
        AppUser user = users.save(new AppUser(email, "test-password-hash"));
        Monitor monitor = monitors.save(new Monitor(
                user.getId(),
                "Lifecycle monitor",
                "https://controlled.invalid/health",
                60,
                "GET",
                5,
                200,
                299,
                2,
                2,
                false));

        monitoring.runCheck(monitor);
        assertTrue(incidents.findFirstByMonitorIdAndResolvedAtIsNullOrderByStartedAtDesc(monitor.getId()).isEmpty());

        monitoring.runCheck(monitor);
        var openIncident = incidents.findFirstByMonitorIdAndResolvedAtIsNullOrderByStartedAtDesc(monitor.getId());
        assertTrue(openIncident.isPresent());
        assertEquals(1, events.findByIncidentIdOrderByCreatedAtAsc(openIncident.orElseThrow().getId()).size());
        assertEquals(1, notifications.findTop100ByUserIdOrderByCreatedAtDesc(user.getId()).size());

        responseCode.set(204);
        monitoring.runCheck(monitor);
        assertTrue(incidents.findFirstByMonitorIdAndResolvedAtIsNullOrderByStartedAtDesc(monitor.getId()).isPresent());

        monitoring.runCheck(monitor);
        assertTrue(incidents.findFirstByMonitorIdAndResolvedAtIsNullOrderByStartedAtDesc(monitor.getId()).isEmpty());

        var timeline = events.findByIncidentIdOrderByCreatedAtAsc(openIncident.orElseThrow().getId());
        assertEquals(2, timeline.size());
        assertEquals("OPENED", timeline.get(0).getEventType());
        assertEquals("RECOVERED", timeline.get(1).getEventType());
        assertEquals(2, notifications.findTop100ByUserIdOrderByCreatedAtDesc(user.getId()).size());
    }
}
