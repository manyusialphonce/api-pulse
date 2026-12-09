# API PULSE — Runtime Verification Report

**Date:** 2026-12-09  
**Environment:** Linux execution container; Java 21.0.12; Node.js 22.16.0; npm 10.9.2.

## Summary

Runtime verification was attempted. A complete application build and runtime test could not be completed because required build tools/dependencies were unavailable and outbound DNS resolution failed. No claim is made that the backend or frontend successfully builds or runs.

## Checks performed

| Check | Result | Evidence |
|---|---|---|
| Java runtime availability | PASS | OpenJDK 21.0.12 detected |
| Node.js runtime availability | PASS | Node.js 22.16.0 detected |
| npm availability | PASS | npm 10.9.2 detected |
| Maven POM XML parsing | PASS | Python XML parser parsed `backend/pom.xml` |
| Frontend package JSON parsing | PASS | Python JSON parser parsed `frontend/package.json` |
| TypeScript config JSON parsing | PASS | Python JSON parser parsed `frontend/tsconfig.json` |
| Docker Compose YAML parsing | PASS | YAML parser accepted `docker-compose.yml` |
| Spring application YAML parsing | PASS | YAML parser accepted `application.yml` |
| GitHub Actions YAML parsing | PASS | YAML parser accepted workflow YAML |
| ZIP archive integrity | PASS | `ZipFile.testzip()` returned no corrupt member |
| Frontend production build | BLOCKED | `npm run build` returned `next: not found`; dependencies are not installed |
| Frontend dependency installation | BLOCKED | `npm install` timed out; DNS lookup for `registry.npmjs.org` failed |
| TypeScript typecheck | BLOCKED | `tsc --noEmit` could not resolve Next.js, React, Recharts and Lucide dependencies/types |
| Backend Maven tests | BLOCKED | Maven and `backend/mvnw` are not present |
| Docker Compose runtime | BLOCKED | Docker CLI is not installed |

## Required next verification on a machine with internet access

1. Install Docker Engine and Docker Compose, or install Java 21, Maven 3.9+, Node.js 22 and npm 10.
2. Copy `.env.example` to `.env`; set a strong random `JWT_SECRET` (at least 32 bytes) and a non-default database password.
3. Run `docker compose up --build` from the project root.
4. Verify `http://localhost:8080/actuator/health` reports healthy and `http://localhost:3000` loads.
5. Register a user, add a public endpoint, run a manual check, and verify persisted check history, incident transitions and analytics.
6. Run `cd backend && mvn test` and `cd frontend && npm ci && npm run build`.
7. Record actual test output and resolve all failures before describing the project as runnable or production-ready.

## Important security follow-up

The current application-level URL/DNS validation is not a complete SSRF defence against DNS rebinding or changes between validation and connection. Public deployment must enforce outbound network restrictions and validate the resolved destination at connection time. Do not expose the MVP publicly as a hardened monitoring service until this is addressed.
