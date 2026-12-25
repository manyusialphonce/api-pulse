package com.apipulse.auth;

import static org.junit.jupiter.api.Assertions.*;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class JwtServiceTest {
    private final JwtService jwt = new JwtService(
            "api-pulse-test-secret-with-at-least-32-bytes",
            60);

    @Test
    void issuedTokenContainsSubjectIdentifierAndExpiration() {
        UUID userId = UUID.randomUUID();
        String token = jwt.issue(userId, "user@example.test");

        assertEquals(userId, jwt.subject(token));
        assertNotNull(UUID.fromString(jwt.tokenId(token)));
        assertTrue(jwt.expiresAt(token).isAfter(java.time.Instant.now()));
    }

    @Test
    void rejectsTokenSignedWithAnotherSecret() {
        String token = jwt.issue(UUID.randomUUID(), "user@example.test");
        JwtService other = new JwtService(
                "a-different-test-secret-with-at-least-32-bytes",
                60);

        assertThrows(RuntimeException.class, () -> other.subject(token));
    }

    @Test
    void rejectsWeakSigningSecret() {
        assertThrows(IllegalStateException.class,
                () -> new JwtService("too-short", 60));
    }
}
