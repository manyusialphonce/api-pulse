package com.apipulse.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    record RegisterRequest(
            @Email @NotBlank String email,
            @NotBlank @Size(min = 12, max = 72) String password) {}

    record LoginRequest(@Email @NotBlank String email, @NotBlank String password) {}

    record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 12, max = 72) String newPassword) {}

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final RevokedTokenRepository revokedTokens;

    public AuthController(
            UserRepository users,
            PasswordEncoder encoder,
            JwtService jwt,
            RevokedTokenRepository revokedTokens) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
        this.revokedTokens = revokedTokens;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, Object> register(@Valid @RequestBody RegisterRequest body) {
        String email = body.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }
        AppUser user = users.save(new AppUser(email, encoder.encode(body.password())));
        return authView(user);
    }

    @PostMapping("/login")
    Map<String, Object> login(@Valid @RequestBody LoginRequest body) {
        AppUser user = users.findByEmailIgnoreCase(body.email().trim())
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
        if (!encoder.matches(body.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid credentials");
        }
        return authView(user);
    }

    @GetMapping("/me")
    Map<String, Object> me(Authentication authentication) {
        UUID userId = (UUID) authentication.getPrincipal();
        AppUser user = users.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        return Map.of("id", user.getId(), "email", user.getEmail());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(@RequestHeader("Authorization") String authorization) {
        String token = bearerToken(authorization);
        revokedTokens.save(new RevokedToken(jwt.tokenId(token), jwt.expiresAt(token)));
    }

    @PostMapping("/change-password")
    @Transactional
    Map<String, Object> changePassword(
            @Valid @RequestBody ChangePasswordRequest body,
            Authentication authentication,
            @RequestHeader("Authorization") String authorization) {
        UUID userId = (UUID) authentication.getPrincipal();
        AppUser user = users.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (!encoder.matches(body.currentPassword(), user.getPasswordHash())) {
            throw new BadCredentialsException("Current password is incorrect");
        }
        if (encoder.matches(body.newPassword(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "New password must be different");
        }
        user.changePasswordHash(encoder.encode(body.newPassword()));
        users.save(user);
        String token = bearerToken(authorization);
        revokedTokens.save(new RevokedToken(jwt.tokenId(token), jwt.expiresAt(token)));
        return Map.of("message", "Password updated. Sign in again.");
    }

    private Map<String, Object> authView(AppUser user) {
        return Map.of(
                "token", jwt.issue(user.getId(), user.getEmail()),
                "user", Map.of("id", user.getId(), "email", user.getEmail()));
    }

    private String bearerToken(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Bearer token required");
        }
        return authorization.substring(7).trim();
    }
}
