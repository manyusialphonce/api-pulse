# REST API

Base URL: `/api/v1`. Requests and responses use JSON unless a response is HTTP 204. Authenticated endpoints require `Authorization: Bearer <token>`.

## Authentication

| Method | Path | Authentication | Description |
|---|---|---|---|
| POST | `/auth/register` | Public | Create a standard USER account; password 12–72 characters |
| POST | `/auth/login` | Public | Authenticate and receive a signed JWT |
| GET | `/auth/me` | Bearer JWT | Return the authenticated account |
| POST | `/auth/logout` | Bearer JWT | Revoke the current token until its expiry |
| POST | `/auth/change-password` | Bearer JWT | Change password after validating the current password; revokes the current token |

Production passwords use BCrypt with work factor 12. Registration cannot assign a role. JWTs include a unique token identifier (`jti`); revoked identifiers are persisted in PostgreSQL.

## Monitors

| Method | Path | Description |
|---|---|---|
| GET | `/monitors` | List the authenticated user's monitors |
| POST | `/monitors` | Create a monitor (`name`, `url`, optional `intervalSeconds`) |
| GET | `/monitors/{id}` | Get an owned monitor |
| PATCH | `/monitors/{id}` | Update an owned monitor (`name`, `url`, `intervalSeconds`, `active`) |
| DELETE | `/monitors/{id}` | Delete an owned monitor and dependent history |
| GET | `/monitors/{id}/checks` | Latest 100 check records |
| GET | `/monitors/{id}/incidents` | Latest 100 incidents |
| POST | `/monitors/{id}/check` | Run a manual check for an owned monitor |

## Analytics

| Method | Path | Description |
|---|---|---|
| GET | `/analytics/overview` | User-level 24-hour overview |
| GET | `/analytics/trends` | Latest 100 checks per monitor for response-time charts |
| GET | `/analytics/incidents` | User-level incident history, newest first |

## Administration

All administration endpoints require the database-backed `ADMIN` role.

| Method | Path | Description |
|---|---|---|
| GET | `/admin/overview` | Platform totals for users, monitors, and incidents |
| GET | `/admin/users` | List user account metadata without password hashes |
| PATCH | `/admin/users/{id}/role` | Change a user's role to `USER` or `ADMIN` |

An administrator cannot demote themselves, and the last remaining administrator cannot be demoted. New registrations always receive `USER`.

## Runtime and measurement semantics

Monitor intervals are limited to 60–3600 seconds. The scheduler polls due monitors every 15 seconds by default. Status is UP for HTTP 200–399 and DOWN otherwise. DNS/request failures are DOWN. Uptime is calculated from recorded checks within the last 24 hours; it is an observation-based estimate, not a guarantee of continuous availability.

## Current API scope

Notifications, preferences, intelligence, and incident event timelines are not yet part of the committed Spring Boot API contract. Do not treat local SQLite-only functionality as production API availability.
