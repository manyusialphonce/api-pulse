package com.apipulse.monitor;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class MonitorEngineConfigurationIntegrationTest {
    @Autowired private MonitorRepository monitors;

    @Test
    void persistsProbePolicyAndAcquiresAtomicLease() {
        Monitor monitor = monitors.save(new Monitor(
                UUID.randomUUID(),
                "Lease test",
                "https://example.com/health",
                120,
                "HEAD",
                7,
                204,
                204,
                3,
                2,
                false));

        assertEquals("HEAD", monitor.getHttpMethod());
        assertEquals(7, monitor.getTimeoutSeconds());
        assertEquals(204, monitor.getExpectedStatusMin());
        assertEquals(3, monitor.getFailureThreshold());

        Instant now = Instant.now();
        Instant leaseUntil = now.plusSeconds(60);
        assertEquals(1, monitors.acquireLease(monitor.getId(), now, leaseUntil));
        assertEquals(0, monitors.acquireLease(monitor.getId(), now, leaseUntil));
        assertEquals(1, monitors.releaseLease(monitor.getId()));
        assertEquals(1, monitors.acquireLease(monitor.getId(), Instant.now(), leaseUntil));
        monitors.releaseLease(monitor.getId());
    }

    @Test
    void scheduledMonitorQueryExcludesTestFixtures() {
        UUID userId = UUID.randomUUID();
        Monitor production = monitors.save(new Monitor(
                userId, "Production monitor", "https://example.com", 300));
        Monitor fixture = monitors.save(new Monitor(
                userId, "Fixture monitor", "https://example.com/test", 300,
                "GET", 10, 200, 399, 1, 1, true));

        var scheduledIds = monitors.findAllByActiveTrueAndTestDataFalse().stream()
                .map(Monitor::getId)
                .toList();

        assertTrue(scheduledIds.contains(production.getId()));
        assertFalse(scheduledIds.contains(fixture.getId()));
    }

    @Test
    void failureAndRecoveryCountersRespectConfiguredThresholds() {
        Monitor monitor = new Monitor(
                UUID.randomUUID(), "Threshold monitor", "https://example.com", 300,
                "GET", 10, 200, 399, 2, 2, false);

        monitor.recordResult("DOWN");
        assertFalse(monitor.failureThresholdReached());
        monitor.recordResult("DOWN");
        assertTrue(monitor.failureThresholdReached());

        monitor.recordResult("UP");
        assertFalse(monitor.recoveryThresholdReached());
        monitor.recordResult("UP");
        assertTrue(monitor.recoveryThresholdReached());
    }
}
