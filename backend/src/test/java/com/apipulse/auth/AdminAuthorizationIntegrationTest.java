package com.apipulse.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
class AdminAuthorizationIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository users;

    @Test
    void normalUserCannotAccessAdminApiAndRoleChangesAreLoadedFromDatabase() throws Exception {
        String email = "rbac-" + UUID.randomUUID() + "@example.test";
        MvcResult registration = mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new Credentials(email, "SecurePassword#2026"))))
                .andExpect(status().isCreated())
                .andReturn();

        String token = objectMapper.readTree(registration.getResponse().getContentAsString())
                .get("token").asText();

        mvc.perform(get("/api/v1/admin/overview")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        AppUser user = users.findByEmailIgnoreCase(email).orElseThrow();
        user.changeRole("ADMIN");
        users.save(user);

        mvc.perform(get("/api/v1/admin/overview")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
    }

    private record Credentials(String email, String password) {}
}
