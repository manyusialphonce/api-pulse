# Security notes and known limitations

Implemented baseline:
- BCrypt password hashing (work factor 12).
- Stateless signed JWT authentication; protected API routes require Bearer tokens.
- Ownership-scoped monitor reads, updates, deletes, checks, and incidents.
- HTTP/HTTPS only; reject URL user-info, local hostnames, IP literals, and DNS answers classified as non-public.
- Redirects are not followed; connect/read timeouts are configured; response bodies are not persisted.
- Database credentials and JWT secret are environment-configured; `.env` is ignored.

Required before public production use:
- Enforce egress firewall/network policy against RFC1918, loopback, link-local, IPv6 ULA, and cloud metadata networks. DNS validation alone cannot eliminate DNS rebinding.
- Use a managed secret store and rotate JWT secrets. Set a strong random JWT secret (at least 32 bytes).
- The current browser client stores the access token in `localStorage`; this is an MVP trade-off. For production, prefer a same-site, HttpOnly, Secure cookie/BFF architecture and add CSRF protections as appropriate.
- Add rate limiting and abuse controls to registration, login, monitor creation, and manual check endpoints.
- Add email verification, password reset, token revocation/refresh strategy, audit logging, and account deletion workflow.
- Add per-user monitor quotas and global concurrency/rate limits.
- Configure CORS for the exact deployed frontend origin; do not use wildcard origins with credentials.
- Review legal/operational permission before monitoring third-party endpoints.

MVP is not a substitute for a dedicated hardened outbound request proxy.
