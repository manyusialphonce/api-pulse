package com.apipulse.preferences;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "user_preferences")
public class UserPreference {
    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "incident_notifications", nullable = false)
    private boolean incidentNotifications = true;

    @Column(name = "recovery_notifications", nullable = false)
    private boolean recoveryNotifications = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected UserPreference() {}

    public UserPreference(UUID userId) {
        this.userId = userId;
        this.incidentNotifications = true;
        this.recoveryNotifications = true;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public UUID getUserId() { return userId; }
    public boolean isIncidentNotifications() { return incidentNotifications; }
    public boolean isRecoveryNotifications() { return recoveryNotifications; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void update(Boolean incidentNotifications, Boolean recoveryNotifications) {
        if (incidentNotifications != null) this.incidentNotifications = incidentNotifications;
        if (recoveryNotifications != null) this.recoveryNotifications = recoveryNotifications;
        this.updatedAt = Instant.now();
    }
}
