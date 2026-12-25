package com.apipulse.admin;

import com.apipulse.auth.AppUser;
import com.apipulse.auth.UserRepository;
import com.apipulse.incident.IncidentRepository;
import com.apipulse.monitor.MonitorRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {
    record RoleRequest(
            @NotBlank @Pattern(regexp = "USER|ADMIN") String role) {}

    private final UserRepository users;
    private final MonitorRepository monitors;
    private final IncidentRepository incidents;

    public AdminController(
            UserRepository users,
            MonitorRepository monitors,
            IncidentRepository incidents) {
        this.users = users;
        this.monitors = monitors;
        this.incidents = incidents;
    }

    @GetMapping("/overview")
    Map<String, Object> overview() {
        return Map.of(
                "totalUsers", users.count(),
                "totalMonitors", monitors.count(),
                "totalIncidents", incidents.count(),
                "openIncidents", incidents.countByResolvedAtIsNull());
    }

    @GetMapping("/users")
    java.util.List<Map<String, Object>> listUsers() {
        return users.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .map(user -> Map.<String, Object>of(
                        "id", user.getId(),
                        "email", user.getEmail(),
                        "role", user.getRole(),
                        "createdAt", user.getCreatedAt()))
                .toList();
    }

    @PatchMapping("/users/{id}/role")
    @Transactional
    Map<String, Object> updateRole(
            @PathVariable UUID id,
            @Valid @RequestBody RoleRequest body,
            Authentication authentication) {
        UUID actorId = (UUID) authentication.getPrincipal();
        AppUser target = users.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (actorId.equals(id) && !"ADMIN".equals(body.role())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Administrators cannot demote themselves");
        }
        if ("ADMIN".equals(target.getRole())
                && "USER".equals(body.role())
                && users.countByRole("ADMIN") <= 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The last administrator cannot be demoted");
        }

        target.changeRole(body.role());
        users.save(target);
        return Map.of("id", target.getId(), "email", target.getEmail(), "role", target.getRole());
    }
}
