# REST API

Base URL: `/api/v1`. JSON requests and responses. Authenticated endpoints require `Authorization: Bearer <token>`.

| Method | Path | Description |
|---|---|---|
| POST | `/auth/register` | Create account; password 12–72 chars |
| POST | `/auth/login` | Authenticate and receive JWT |
| GET | `/monitors` | List current user's monitors |
| POST | `/monitors` | Create monitor (`name`, `url`, optional `intervalSeconds`) |
| GET | `/monitors/{id}` | Get owned monitor |
| PATCH | `/monitors/{id}` | Update monitor (`name`, `url`, `intervalSeconds`, `active`) |
| DELETE | `/monitors/{id}` | Delete monitor and dependent history |
| GET | `/monitors/{id}/checks` | Latest 100 check records |
| GET | `/monitors/{id}/incidents` | Latest 100 incidents |
| POST | `/monitors/{id}/check` | Run a manual check |
| GET | `/analytics/overview` | User-level 24-hour overview |
| GET | `/analytics/trends` | Latest 100 checks per monitor for response-time chart |
| GET | `/analytics/incidents` | User-level incident history, newest first |

Monitor intervals are limited to 60–3600 seconds. The scheduler polls due monitors every 15 seconds by default. Status is UP for HTTP 200–399 and DOWN otherwise. DNS/request failures are DOWN. Uptime is calculated from recorded checks within the last 24 hours; it is an observation-based estimate, not a guarantee of continuous availability.
