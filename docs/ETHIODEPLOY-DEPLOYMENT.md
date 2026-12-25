# API PULSE — Spring Boot deployment handoff

## Deployment source

Deploy the Spring Boot API from the repository's `backend/` directory, not the repository-root frontend Dockerfile.

- Dockerfile: `backend/Dockerfile`
- Build context: `backend/`
- Runtime port: `PORT` (defaults to 8080)
- Health endpoint: `/actuator/health` and `/healthz`
- Java: 21
- Database: PostgreSQL 16+
- Schema migrations: Flyway (enabled by default)

The repository-root `Dockerfile` builds the Next.js frontend and must not be selected for the backend service.

## Required runtime environment

Configure these values in the hosting dashboard's secret/environment settings. Do not commit real values.

| Variable | Requirement |
|---|---|
| `DATABASE_URL` | PostgreSQL JDBC URL or provider URL supported by `DatabaseConfig` |
| `DATABASE_USERNAME` | Database username |
| `DATABASE_PASSWORD` | Database password |
| `JWT_SECRET` | Cryptographically random secret of at least 32 bytes |
| `PORT` | Injected by the hosting platform; otherwise the app defaults to 8080 |
| `FRONTEND_ORIGIN` | Exact deployed frontend origin, including scheme and hostname |
| `FLYWAY_ENABLED` | Defaults to `true`; keep enabled for normal forward migrations |
| `JPA_DDL_AUTO` | Defaults to `validate`; do not use `update` in production |

The service intentionally has no fallback production database password or JWT secret. Missing mandatory settings must fail startup rather than silently using development credentials.

## Safe rollout procedure

1. Confirm the hosting provider is configured to build `backend/Dockerfile` with `backend/` as its build context.
2. Confirm the database addon points to the existing API PULSE PostgreSQL database. Do not create a new empty database accidentally if existing user data must be preserved.
3. Take a database backup before deploying any migration.
4. Verify the existing Flyway history and applied migration versions. The current source contains V1–V5:
   - V1: initial users, monitors, checks, and incidents schema.
   - V2: persistent revoked JWT identifiers.
   - V3: database-backed USER/ADMIN roles.
   - V4: notifications, notification preferences, and incident event timelines.
   - V5: per-monitor probe configuration, test-fixture flag, check counters, and scheduler leases.
   Do not manually mark migrations as applied.
5. Configure all required environment variables and the exact frontend CORS origin.
6. Deploy and inspect startup logs. Stop rollout if datasource authentication, Flyway validation, schema validation, or health checks fail.
7. Verify `GET /actuator/health` and `GET /healthz` return HTTP 200.
8. Test registration, login, `GET /api/v1/auth/me`, monitor CRUD, manual checks, preferences, notifications, intelligence, admin role restrictions, logout, and rejection of a revoked token using dedicated test accounts.
9. Register the intended first administrator account, then grant its role through a controlled database session using the procedure in `docs/SECURITY.md`. Never grant ADMIN through registration or seed test credentials into production.
10. Confirm the production frontend uses the deployed Spring Boot API URL. Do not use the local SQLite backend as a production fallback.

## Rollback and data safety

- Never reset, drop, or recreate the existing production database to make a deployment pass.
- Flyway migrations must remain forward-only and non-destructive.
- If a migration fails, stop deployment, preserve logs, restore from the verified backup only under an explicit recovery plan, and fix the migration on a separate test database before retrying.
- Do not put test fixtures or seeded test accounts into the production database.

## Verification boundary

This document is a deployment handoff, not proof that the provider deployment is healthy. The service is not production-ready until the provider build, startup, PostgreSQL migrations, health endpoints, authentication, role enforcement, token revocation, monitor lifecycle, and Web/Android integration tests have been observed successfully.
