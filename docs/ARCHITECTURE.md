# Architecture

API PULSE is a small modular monolith. The Spring Boot service owns authentication, monitor configuration, scheduled checks, incident lifecycle, and analytics. PostgreSQL is the source of truth. The Next.js application is a browser client and never connects directly to the database.

## Modules
- `auth`: account registration, BCrypt password hashing, signed JWTs.
- `monitor`: endpoint ownership, CRUD, and URL policy.
- `check`: scheduled and manual HTTP checks, persisted observations.
- `incident`: one open incident per monitor; recovery resolves it.
- `analytics`: aggregates persisted checks for the last 24 hours.

## Data flow
1. A user creates a monitor through the authenticated REST API.
2. The URL policy validates HTTP(S), resolves DNS, and rejects local/private addresses.
3. The scheduler selects active monitors whose last check is due.
4. A bounded GET request is made without following redirects or retaining response bodies.
5. The result is persisted; DOWN opens an incident and UP resolves an open incident.
6. The dashboard reads persisted monitor and analytics resources.

## Important deployment constraint
Application-level DNS checks are not a complete SSRF boundary because DNS can change between validation and connection. Production deployments MUST enforce outbound network policy at the container/host/network layer, deny private/link-local/metadata ranges, and ideally pin validated DNS results to the actual connection. Keep the monitoring worker in a restricted egress network. Do not expose this service publicly before that control is implemented and verified.

## Component overview

```mermaid
flowchart TD
  Browser[Next.js dashboard] -->|Bearer JWT / REST| API[Spring Boot API]
  API --> Auth[Identity module]
  API --> Monitors[Monitor module]
  Scheduler[Spring scheduler] --> Checks[Monitoring engine]
  Monitors --> Checks
  Checks --> Public[Public HTTP endpoints]
  Checks --> Incidents[Incident lifecycle]
  Auth --> DB[(PostgreSQL)]
  Monitors --> DB
  Checks --> DB
  Incidents --> DB
  API --> Analytics[Analytics module]
  Analytics --> DB
```
