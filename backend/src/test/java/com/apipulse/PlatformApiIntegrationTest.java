package com.apipulse;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.apipulse.auth.UserRepository;
import com.apipulse.incident.Incident;
import com.apipulse.incident.IncidentEvent;
import com.apipulse.incident.IncidentEventRepository;
import com.apipulse.incident.IncidentRepository;
import com.apipulse.monitor.Monitor;
import com.apipulse.monitor.MonitorRepository;
import com.apipulse.notification.UserNotification;
import com.apipulse.notification.UserNotificationRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class PlatformApiIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository users;
    @Autowired private MonitorRepository monitors;
    @Autowired private IncidentRepository incidents;
    @Autowired private IncidentEventRepository events;
    @Autowired private UserNotificationRepository notifications;

    @Test
    void preferencesNotificationsAndIntelligenceAreAvailableAndUserScoped() throws Exception {
        Account first = register("platform-a-");
        Account second = register("platform-b-");

        mvc.perform(get("/api/v1/preferences")
                        .header("Authorization", bearer(first.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.incidentNotifications").value(true))
                .andExpect(jsonPath("$.recoveryNotifications").value(true));

        mvc.perform(patch("/api/v1/preferences")
                        .header("Authorization", bearer(first.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"incidentNotifications\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.incidentNotifications").value(false))
                .andExpect(jsonPath("$.recoveryNotifications").value(true));

        mvc.perform(get("/api/v1/analytics/intelligence")
                        .header("Authorization", bearer(first.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INSUFFICIENT_DATA"));

        var firstUser = users.findByEmailIgnoreCase(first.email()).orElseThrow();
        var secondUser = users.findByEmailIgnoreCase(second.email()).orElseThrow();
        UserNotification notification = notifications.save(new UserNotification(
                firstUser.getId(), "TEST_EVENT", "Private notification", "Only its owner can read this."));

        mvc.perform(get("/api/v1/notifications")
                        .header("Authorization", bearer(first.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(1))
                .andExpect(jsonPath("$.items[0].title").value("Private notification"));

        mvc.perform(patch("/api/v1/notifications/" + notification.getId() + "/read")
                        .header("Authorization", bearer(second.token())))
                .andExpect(status().isNotFound());

        mvc.perform(post("/api/v1/notifications/read-all")
                        .header("Authorization", bearer(first.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.updated").value(1));

        Monitor monitor = monitors.save(new Monitor(firstUser.getId(), "Owned monitor", "https://example.com", 300));
        Incident incident = incidents.save(new Incident(monitor.getId(), "Controlled test incident"));
        events.save(new IncidentEvent(incident.getId(), "OPENED", "Test incident opened."));

        mvc.perform(get("/api/v1/incidents/" + incident.getId())
                        .header("Authorization", bearer(first.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.monitorName").value("Owned monitor"))
                .andExpect(jsonPath("$.timeline[0].type").value("OPENED"));

        mvc.perform(get("/api/v1/incidents/" + incident.getId())
                        .header("Authorization", bearer(second.token())))
                .andExpect(status().isNotFound());
    }

    private Account register(String prefix) throws Exception {
        String email = prefix + UUID.randomUUID() + "@example.test";
        MvcResult result = mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new Credentials(email, "SecurePassword#2026"))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return new Account(email, body.get("token").asText());
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private record Credentials(String email, String password) {}
    private record Account(String email, String token) {}
}
