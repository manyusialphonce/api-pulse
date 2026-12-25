ALTER TABLE monitors
    ADD COLUMN http_method VARCHAR(8) NOT NULL DEFAULT 'GET',
    ADD COLUMN timeout_seconds INTEGER NOT NULL DEFAULT 10,
    ADD COLUMN expected_status_min INTEGER NOT NULL DEFAULT 200,
    ADD COLUMN expected_status_max INTEGER NOT NULL DEFAULT 399,
    ADD COLUMN failure_threshold INTEGER NOT NULL DEFAULT 1,
    ADD COLUMN recovery_threshold INTEGER NOT NULL DEFAULT 1,
    ADD COLUMN consecutive_failures INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN consecutive_successes INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN is_test_data BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN locked_until TIMESTAMPTZ;

ALTER TABLE monitors
    ADD CONSTRAINT chk_monitors_http_method CHECK (http_method IN ('GET', 'HEAD')),
    ADD CONSTRAINT chk_monitors_timeout CHECK (timeout_seconds BETWEEN 1 AND 30),
    ADD CONSTRAINT chk_monitors_expected_status CHECK (
        expected_status_min BETWEEN 100 AND 599
        AND expected_status_max BETWEEN expected_status_min AND 599
    ),
    ADD CONSTRAINT chk_monitors_failure_threshold CHECK (failure_threshold BETWEEN 1 AND 10),
    ADD CONSTRAINT chk_monitors_recovery_threshold CHECK (recovery_threshold BETWEEN 1 AND 10),
    ADD CONSTRAINT chk_monitors_check_counters CHECK (
        consecutive_failures >= 0 AND consecutive_successes >= 0
    );

CREATE INDEX idx_monitors_scheduler_lease
    ON monitors (active, is_test_data, locked_until);
