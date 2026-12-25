package com.apipulse.monitor;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "monitors")
public class Monitor {
    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 2048)
    private String url;

    @Column(name = "interval_seconds", nullable = false)
    private int intervalSeconds;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "http_method", nullable = false, length = 8)
    private String httpMethod = "GET";

    @Column(name = "timeout_seconds", nullable = false)
    private int timeoutSeconds = 10;

    @Column(name = "expected_status_min", nullable = false)
    private int expectedStatusMin = 200;

    @Column(name = "expected_status_max", nullable = false)
    private int expectedStatusMax = 399;

    @Column(name = "failure_threshold", nullable = false)
    private int failureThreshold = 1;

    @Column(name = "recovery_threshold", nullable = false)
    private int recoveryThreshold = 1;

    @Column(name = "consecutive_failures", nullable = false)
    private int consecutiveFailures;

    @Column(name = "consecutive_successes", nullable = false)
    private int consecutiveSuccesses;

    @Column(name = "is_test_data", nullable = false)
    private boolean testData;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Monitor() {}

    public Monitor(UUID userId, String name, String url, int intervalSeconds) {
        this(userId, name, url, intervalSeconds, "GET", 10, 200, 399, 1, 1, false);
    }

    public Monitor(
            UUID userId,
            String name,
            String url,
            int intervalSeconds,
            String httpMethod,
            int timeoutSeconds,
            int expectedStatusMin,
            int expectedStatusMax,
            int failureThreshold,
            int recoveryThreshold,
            boolean testData) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.name = name;
        this.url = url;
        this.intervalSeconds = intervalSeconds;
        this.active = true;
        this.httpMethod = httpMethod;
        this.timeoutSeconds = timeoutSeconds;
        this.expectedStatusMin = expectedStatusMin;
        this.expectedStatusMax = expectedStatusMax;
        this.failureThreshold = failureThreshold;
        this.recoveryThreshold = recoveryThreshold;
        this.testData = testData;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public String getName() { return name; }
    public String getUrl() { return url; }
    public int getIntervalSeconds() { return intervalSeconds; }
    public boolean isActive() { return active; }
    public String getHttpMethod() { return httpMethod; }
    public int getTimeoutSeconds() { return timeoutSeconds; }
    public int getExpectedStatusMin() { return expectedStatusMin; }
    public int getExpectedStatusMax() { return expectedStatusMax; }
    public int getFailureThreshold() { return failureThreshold; }
    public int getRecoveryThreshold() { return recoveryThreshold; }
    public int getConsecutiveFailures() { return consecutiveFailures; }
    public int getConsecutiveSuccesses() { return consecutiveSuccesses; }
    public boolean isTestData() { return testData; }
    public Instant getLockedUntil() { return lockedUntil; }
    public Instant getCreatedAt() { return createdAt; }

    public void update(String name, String url, int intervalSeconds, boolean active) {
        this.name = name;
        this.url = url;
        this.intervalSeconds = intervalSeconds;
        this.active = active;
        this.updatedAt = Instant.now();
    }

    public void updateProbeConfiguration(
            String httpMethod,
            Integer timeoutSeconds,
            Integer expectedStatusMin,
            Integer expectedStatusMax,
            Integer failureThreshold,
            Integer recoveryThreshold) {
        if (httpMethod != null) this.httpMethod = httpMethod;
        if (timeoutSeconds != null) this.timeoutSeconds = timeoutSeconds;
        if (expectedStatusMin != null) this.expectedStatusMin = expectedStatusMin;
        if (expectedStatusMax != null) this.expectedStatusMax = expectedStatusMax;
        if (failureThreshold != null) this.failureThreshold = failureThreshold;
        if (recoveryThreshold != null) this.recoveryThreshold = recoveryThreshold;
        this.updatedAt = Instant.now();
    }

    public void recordResult(String result) {
        if ("DOWN".equals(result)) {
            consecutiveFailures++;
            consecutiveSuccesses = 0;
        } else {
            consecutiveSuccesses++;
            consecutiveFailures = 0;
        }
        updatedAt = Instant.now();
    }

    public boolean failureThresholdReached() {
        return consecutiveFailures >= failureThreshold;
    }

    public boolean recoveryThresholdReached() {
        return consecutiveSuccesses >= recoveryThreshold;
    }
}
