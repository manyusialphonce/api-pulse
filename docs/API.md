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
| POST | `/monitors` | Create a monitor |
| GET | `/monitors/{id}` | Get an owned monitor |
| PATCH | `/monitors/{id}` | Update an owned monitor |
| DELETE | `/monitors/{id}` | Delete an owned monitor and dependent history |
| GET | `/monitors/{id}/checks` | Latest 100 check records |
| GET | `/monitors/{id}/incidents` | Latest 100 incidents |
| POST | `/monitors/{id}/check` | Run a manual check for an owned monitor |

Create/update monitor fields:
- Required: `name`, `url`, `intervalSeconds` (60–3600).
- Optional: `httpMethod` (`GET` or `HEAD`), `timeoutSeconds` (1–30), `expectedStatusMin` and `expectedStatusMax` (100–599), `failureThreshold` and `recoveryThreshold` (1–10).
- Defaults: GET, 10-second timeout, expected HTTP 200–399, failure threshold 1, recovery threshold 1.
- Test-data flag is server-managed and is never accepted from public monitor requests.

The scheduler excludes test fixtures, uses a PostgreSQL lease to prevent overlapping scheduled checks across application instances, and evaluates incidents using the configured failure/recovery thresholds.

## Analytics and intelligence

| Method | Path | Description |
|---|---|---|
| GET | `/analytics/overview` | User-level 24-hour overview |
| GET | `/analytics/trends` | Latest 100 checks per monitor for response-time charts |
| GET | `/analytics/incidents` | User-level incident history, newest first |
| GET | `/analytics/intelligence` | Rule-based reliability insights calculated from recorded monitor checks and open incidents |

## Incidents

| Method | Path | Description |
|---|---|---|
| GET | `/incidents/{id}` | Owned incident detail and persisted event timeline |

## Notifications and preferences

| Method | Path | Description |
|---|---|---|
| GET | `/notifications` | Latest 100 notifications and unread count for the current user |
| PATCH | `/notifications/{id}/read` | Mark one owned notification as read |
| POST | `/notifications/read-all` | Mark the latest 100 notifications as read |
| GET | `/preferences` | Read notification preferences; defaults are enabled |
| PATCH | `/preferences` | Update `incidentNotifications` and/or `recoveryNotifications` |

## Administration

All administration endpoints require the database-backed `ADMIN` role.

| Method | Path | Description |
|---|---|---|
| GET | `/admin/overview` | Platform totals for users, monitors, and incidents |
| GET | `/admin/users` | List user account metadata without password hashes |
| PATCH | `/admin/users/{id}/role` | Change a user's role to `USER` or `ADMIN` |

An administrator cannot demote themselves, and the last remaining administrator cannot be demoted. New registrations always receive `USER`.

## Runtime and measurement semantics

Monitor intervals are limited to 60–3600 seconds. The scheduler polls due monitors every 15 seconds by default. Status is UP only when the response code falls within the monitor's expected range. Uptime is calculated from recorded checks within the last 24 hours; it is an observation-based estimate, not a guarantee of continuous availability.

The monitoring engine records incident events and preference-aware in-app notifications when incidents open or recover. External email/SMS delivery is not implemented by these endpoints.
