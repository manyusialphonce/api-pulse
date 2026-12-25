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
class AuthApiIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper objectMapper;

    @Test
    void registrationPasswordChangeAndLogoutRevokeTokens() throws Exception {
        String email = "integration-" + UUID.randomUUID() + "@example.test";
        String initialPassword = "InitialPassword#2026";
        String changedPassword = "ChangedPassword#2026";

        MvcResult registration = mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new Credentials(email, initialPassword))))
                .andExpect(status().isCreated())
                .andReturn();

        String initialToken = tokenFrom(registration);
        mvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + initialToken))
                .andExpect(status().isOk());

        mvc.perform(post("/api/v1/auth/change-password")
                        .header("Authorization", "Bearer " + initialToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new PasswordChange(initialPassword, changedPassword))))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + initialToken))
                .andExpect(status().is4xxClientError());

        MvcResult login = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new Credentials(email, changedPassword))))
                .andExpect(status().isOk())
                .andReturn();

        String newToken = tokenFrom(login);
        mvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + newToken))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + newToken))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void accountEndpointsRequireAuthentication() throws Exception {
        mvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().is4xxClientError());

        mvc.perform(post("/api/v1/auth/logout"))
                .andExpect(status().is4xxClientError());

        mvc.perform(post("/api/v1/auth/change-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"old-password\",\"newPassword\":\"new-password-long\"}"))
                .andExpect(status().is4xxClientError());
    }

    private String tokenFrom(MvcResult result) throws Exception {
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return body.get("token").asText();
    }

    private record Credentials(String email, String password) {}
    private record PasswordChange(String currentPassword, String newPassword) {}
}
