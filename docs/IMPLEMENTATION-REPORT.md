# API PULSE — Implementation Report

Date: 2026-12-09

## Delivered
- Spring Boot 3 / Java 21 backend with identity, monitor, check, incident, analytics, and common error-handling packages.
- PostgreSQL schema migration and Hibernate schema validation.
- BCrypt password hashing and signed JWT bearer authentication.
- Owner-scoped monitor CRUD and history endpoints.
- Scheduled and manual HTTP checks with timeout and redirect restrictions.
- Persisted status/latency observations and incident open/recovery lifecycle.
- Observation-based uptime and response-time aggregates.
- Next.js dashboard with registration/login, monitor management, overview cards, response-time chart, and recent incidents.
- Dockerfiles, Compose, environment template, CI workflow, README, docs, and deployment guides.

## CI verification
- Commit `a6cffd404ca7f038602054fcdaf1e06c99f149d6`, workflow run #30 (`48250911225`): SUCCESS.
- Backend tests job: PASS.
- Frontend production build job: PASS.
- Subsequent deployment-preparation commits add provider DATABASE_URL conversion, injected PORT/forwarded-header support, deployment documentation, and unit tests for PostgreSQL URL parsing. Their CI verification is pending.

## Free deployment preparation
- Added EthioDeploy-specific Spring Boot PostgreSQL URL parsing, preserving local JDBC configuration.
- Backend now accepts the provider-injected `PORT` and forwarded HTTPS headers.
- Added unit coverage for provider URL parsing, credentials, query parameters, and default PostgreSQL port.
- Added `docs/ETHIODEPLOY-DEPLOYMENT.md` with strict $0-only deployment steps and resource constraints.
- Updated Vercel deployment guidance to use the EthioDeploy backend.

## Not yet verified
- Latest commits' CI results.
- EthioDeploy account authorization and first deployment.
- Runtime memory/startup compatibility on the 256 MB Free service.
- Live PostgreSQL connectivity and Flyway migration on the provider.
- Vercel deployment and public URL reachability.
- Full browser end-to-end behavior and production security hardening.

## Known limitations / hardening gates
- Application DNS validation is not a complete SSRF defense. Enforce network-level egress restrictions and connection-time destination validation before public production use.
- No rate limiting, account verification, password reset, refresh-token/revocation flow, or managed secret integration.
- Browser token is held in localStorage; production should move to a safer HttpOnly cookie/BFF pattern.
- In-process scheduler is for a single backend instance; multi-replica deployments need distributed coordination.
- UI does not yet include monitor edit and dedicated per-monitor detail screens.
- EthioDeploy Free sleeps after 30 minutes without inbound traffic; scheduled monitoring is not continuous while the service sleeps.

## Overall status
Source is committed to GitHub. Earlier CI run #30 passed both backend and frontend jobs. The latest deployment changes require a fresh CI pass, and no live deployment is claimed yet. The free hosting option is a constrained demo target, not production-ready infrastructure.
