CREATE TABLE users (
  id UUID PRIMARY KEY,
  email VARCHAR(254) NOT NULL UNIQUE,
  password_hash VARCHAR(100) NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE monitors (
  id UUID PRIMARY KEY,
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  name VARCHAR(100) NOT NULL,
  url VARCHAR(2048) NOT NULL,
  interval_seconds INTEGER NOT NULL DEFAULT 300 CHECK (interval_seconds BETWEEN 60 AND 3600),
  active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_monitors_user ON monitors(user_id);
CREATE TABLE monitor_checks (
  id UUID PRIMARY KEY,
  monitor_id UUID NOT NULL REFERENCES monitors(id) ON DELETE CASCADE,
  status VARCHAR(16) NOT NULL CHECK (status IN ('UP','DOWN')),
  http_status INTEGER,
  response_time_ms BIGINT NOT NULL CHECK (response_time_ms >= 0),
  error_message VARCHAR(300),
  checked_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_checks_monitor_time ON monitor_checks(monitor_id, checked_at DESC);
CREATE TABLE incidents (
  id UUID PRIMARY KEY,
  monitor_id UUID NOT NULL REFERENCES monitors(id) ON DELETE CASCADE,
  started_at TIMESTAMPTZ NOT NULL,
  resolved_at TIMESTAMPTZ,
  cause VARCHAR(300),
  CONSTRAINT incident_resolution_after_start CHECK (resolved_at IS NULL OR resolved_at >= started_at)
);
CREATE INDEX idx_incidents_monitor_time ON incidents(monitor_id, started_at DESC);
CREATE UNIQUE INDEX uq_open_incident_per_monitor ON incidents(monitor_id) WHERE resolved_at IS NULL;
