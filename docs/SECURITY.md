# Security controls and remaining work

## Implemented in the production Spring Boot source

- BCrypt password hashing with work factor 12.
- Stateless signed JWT authentication with signature and expiry validation.
- JWTs contain a unique `jti`; logout and password change persist the current token identifier in PostgreSQL so it cannot be reused.
- Public access is limited to GET health endpoints and POST registration/login. Other API routes require a valid Bearer token.
- Registration does not accept a caller-supplied role.
- Monitor reads, updates, deletes, checks, and incident history are scoped to the authenticated user's ID.
- HTTP/HTTPS only; reject URL user-info, local hostnames, IP literals, and DNS answers classified as non-public.
- Redirects are not followed; connect/read timeouts are configured; response bodies are not persisted.
- Production datasource credentials and JWT signing secret have no source-code fallback; the application fails to start if required values are absent.
- Flyway migrations are enabled by default and Hibernate schema mutation is disabled; schema validation is enabled by default.

## Important limitations and required hardening

- Token revocation currently covers the token used for logout or password change. A full “log out all devices” mechanism and password-change invalidation of every existing session still require a per-user token version or session registry.
- Role-based administration and administrative APIs are not yet implemented. No account should be granted administrator privileges through registration.
- Add egress firewall/network policy against RFC1918, loopback, link-local, IPv6 ULA, and cloud metadata networks. DNS validation alone cannot eliminate DNS rebinding or time-of-check/time-of-use races.
- Add rate limiting and abuse controls to registration, login, monitor creation, and manual check endpoints.
- Add email verification, password reset, audit logging, and account deletion workflow.
- Add per-user monitor quotas and global concurrency/rate limits.
- Configure CORS for the exact deployed frontend origin; do not use wildcard origins with credentials.
- The current browser client stores access tokens in `localStorage`; this is an MVP trade-off. For production, prefer a same-site, HttpOnly, Secure cookie/BFF architecture and add CSRF protections as appropriate.
- Review legal/operational permission before monitoring third-party endpoints.

A passing unit test or CI build is not a substitute for a PostgreSQL migration test, deployment verification, or an independent security review.
