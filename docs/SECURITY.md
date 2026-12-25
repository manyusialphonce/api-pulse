# Security controls and remaining work

## Implemented in the production Spring Boot source

- BCrypt password hashing with work factor 12.
- Stateless signed JWT authentication with signature and expiry validation.
- JWTs contain a unique `jti`; logout and password change persist the current token identifier in PostgreSQL so it cannot be reused.
- Public access is limited to GET health endpoints and POST registration/login. Other API routes require a valid Bearer token.
- Registration always creates a `USER`; it cannot accept a caller-supplied role.
- User roles are read from PostgreSQL on each authenticated request. Admin routes require `ROLE_ADMIN`.
- Admin role changes cannot demote the acting administrator or the last remaining administrator.
- Monitor reads, updates, deletes, checks, and incident history are scoped to the authenticated user's ID.
- Monitor test fixtures are excluded from scheduled monitoring.
- Scheduled checks use atomic PostgreSQL leases to avoid overlapping work across application instances.
- Monitor probes support GET/HEAD, per-monitor timeouts, expected status ranges, and configurable failure/recovery thresholds.
- Incident opening/recovery, event timeline writes, and in-app notifications are persisted together in a database transaction.
- HTTP/HTTPS only; reject URL user-info, local hostnames, IP literals, and DNS answers classified as non-public.
- Redirects are not followed; request timeouts are bounded; response bodies are not persisted.
- Production datasource credentials and JWT signing secret have no source-code fallback; the application fails to start if required values are absent.
- Flyway migrations are enabled by default and Hibernate schema mutation is disabled; schema validation is enabled by default.

## First administrator bootstrap

New registrations are always `USER`. After registering the first trusted administrator account, grant the initial role through a controlled database administration session (never through a public API or client):

```sql
UPDATE users
SET role = 'ADMIN'
WHERE lower(email) = lower('trusted-admin@example.com');
```

Verify exactly one intended account was updated. Do not commit credentials or run this against an unverified database.

## Important limitations and required hardening

- Token revocation currently covers the token used for logout or password change. A full “log out all devices” mechanism and password-change invalidation of every existing session still require a per-user token version or session registry.
- Scheduler leases prevent overlapping work, but the current scheduler processes due monitors sequentially; a bounded parallel worker pool is future work.
- Add egress firewall/network policy against RFC1918, loopback, link-local, IPv6 ULA, and cloud metadata networks. DNS validation alone cannot eliminate DNS rebinding or time-of-check/time-of-use races.
- Add rate limiting and abuse controls to registration, login, monitor creation, and manual check endpoints.
- Add email verification, password reset, audit logging, and account deletion workflow.
- Add per-user monitor quotas and global concurrency/rate limits.
- Configure CORS for the exact deployed frontend origin; do not use wildcard origins with credentials.
- The current browser client stores access tokens in `localStorage`; this is an MVP trade-off. For production, prefer a same-site, HttpOnly, Secure cookie/BFF architecture and add CSRF protections as appropriate.
- Review legal/operational permission before monitoring third-party endpoints.

A passing unit test or CI build is not a substitute for a PostgreSQL migration test, deployment verification, or an independent security review.
