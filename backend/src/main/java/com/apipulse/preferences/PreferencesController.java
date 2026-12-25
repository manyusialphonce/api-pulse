package com.apipulse.preferences;

import jakarta.validation.Valid;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/preferences")
public class PreferencesController {
    record UpdateRequest(Boolean incidentNotifications, Boolean recoveryNotifications) {}

    private final UserPreferenceRepository preferences;

    public PreferencesController(UserPreferenceRepository preferences) {
        this.preferences = preferences;
    }

    @GetMapping
    Map<String, Object> get(Authentication authentication) {
        UUID userId = (UUID) authentication.getPrincipal();
        return view(preferences.findById(userId)
                .orElseGet(() -> preferences.save(new UserPreference(userId))));
    }

    @PatchMapping
    Map<String, Object> update(
            @Valid @RequestBody UpdateRequest body,
            Authentication authentication) {
        UUID userId = (UUID) authentication.getPrincipal();
        UserPreference preference = preferences.findById(userId)
                .orElseGet(() -> new UserPreference(userId));
        preference.update(body.incidentNotifications(), body.recoveryNotifications());
        return view(preferences.save(preference));
    }

    private Map<String, Object> view(UserPreference preference) {
        return Map.of(
                "incidentNotifications", preference.isIncidentNotifications(),
                "recoveryNotifications", preference.isRecoveryNotifications(),
                "updatedAt", preference.getUpdatedAt());
    }
}
