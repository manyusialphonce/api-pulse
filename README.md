# API PULSE

**Real-Time API Monitoring & Uptime Intelligence**

API PULSE is a full-stack monitoring MVP for tracking public HTTP endpoints, recording response times and status codes, and managing downtime incidents.

> Monitoring results are based on real HTTP checks recorded by the application. The project is an MVP and must receive the additional network-level SSRF protections documented in `docs/SECURITY.md` before public production deployment.

## Features
- Account registration and JWT login.
- User-owned endpoint monitoring.
- Scheduled and manual HTTP health checks.
- Response-time and HTTP status recording.
- Incident creation on downtime and resolution on recovery.
- 24-hour uptime and response-time overview.
- Response-time trend chart based on recorded observations.
- Recent incident and recovery history.
- PostgreSQL persistence and Flyway migrations.
- Responsive Next.js dashboard.
- Docker Compose development stack.

## Stack
Java 21 · Spring Boot 3.5 · Spring Security · PostgreSQL · Flyway · Next.js 15 · React 19 · TypeScript · Tailwind CSS 4 · Docker

## Run locally

### Prerequisites
- Docker Engine + Docker Compose plugin.
- Or Java 21, Maven 3.9+, Node.js 22+, npm 10+, PostgreSQL 17.

### Docker
1. Copy `.env.example` to `.env`.
2. Set `DATABASE_PASSWORD` and a cryptographically random `JWT_SECRET` (at least 32 bytes).
3. Build/run: `docker compose up --build`.
4. Frontend: `http://localhost:3000`; backend health: `http://localhost:8080/actuator/health`.

### Run services separately
Backend:
```bash
cd backend
mvn spring-boot:run
```
Frontend:
```bash
cd frontend
npm install
NEXT_PUBLIC_API_URL=http://localhost:8080/api/v1 npm run dev
```

## Deployment

The current free-tier deployment target is:
- [Koyeb backend + Neon PostgreSQL deployment guide](DEPLOYMENT_KOYEB_NEON.md)
- [Vercel frontend deployment](docs/VERCEL-DEPLOYMENT.md)

Koyeb Free has strict CPU/RAM limits and scales to zero after inactivity; Neon Free also scales database compute to zero. This setup is for an MVP/demo, not continuous production-grade monitoring. Complete every verification step before switching traffic, and keep the previous EthioDeploy database until any required data migration is confirmed. Do not upgrade or enter billing details.

Previous deployment references (not the current target):
- [EthioDeploy deployment notes](docs/ETHIODEPLOY-DEPLOYMENT.md)
- [Render deployment notes](docs/RENDER-DEPLOYMENT.md)

## API documentation
See [`docs/API.md`](docs/API.md), [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md), and [`docs/SECURITY.md`](docs/SECURITY.md).

## Testing
Backend tests: `cd backend && mvn test`.
Frontend production build: `cd frontend && npm install && npm run build`.

## Current MVP limitations
- No email verification, password reset, notifications, or team workspaces.
- Analytics are observation-based and limited to the latest 500 checks per monitor in the overview query.
- Scheduler runs in the application process; multiple backend replicas require distributed scheduling/locking before scaling horizontally.
- Application-level DNS checks do not fully prevent DNS rebinding; production requires strict network egress controls.
- Frontend currently provides authentication, monitor creation/listing/manual check/deletion, overview metrics, response-time trends, and recent incident history; editable monitor UI and per-monitor detail screens are follow-up work.

## License
MIT — see `LICENSE`.
