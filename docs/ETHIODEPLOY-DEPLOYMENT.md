# API PULSE — EthioDeploy Free Deployment

This guide uses the provider's $0 Free plan only. Do not select a paid plan, start a paid trial, or add a payment method.

## Free-plan constraints

According to the provider's published Spring Boot guide, Free includes one project, 256 MB RAM, 0.5 CPU, HTTPS, and an optional managed database addon with 512 MB storage. The web service sleeps after 30 minutes without inbound traffic; the first request after sleep can wait for startup. These limits are suitable only for a small demo and are not a production availability guarantee.

The API PULSE backend uses Spring Web, Spring Security, Spring Data JPA, Flyway, PostgreSQL and Actuator. This is a relatively heavy Java stack for 256 MB. A successful GitHub CI build does not prove that it will fit the provider's runtime memory or startup limits. The first live deployment is an experiment that must be checked in runtime logs and metrics.

## 1. Create the backend project

1. Open [EthioDeploy](https://ethiodeploy.com/) and sign in with GitHub.
2. Authorize its GitHub App for **only** the `manyusialphonce/api-pulse` repository.
3. Create a new project from that repository and select branch `main`.
4. Set **Root Directory** to `backend`. This is required because the Maven `pom.xml` is inside that folder.
5. Leave the build and start commands on automatic detection. The project targets Java 21.
6. Keep the project on the **Free ($0)** plan. Do not enter billing details or select an upgrade.

## 2. Add PostgreSQL

1. Open the project's Addons tab and add the managed PostgreSQL addon, selecting the Free option if prompted.
2. Confirm the database addon is part of the same free project and shows the published 512 MB allowance.
3. The platform injects `DATABASE_URL` in `postgres://user:password@host:5432/database` format. The backend now converts that provider URL into the JDBC format required by Spring.
4. Never copy database credentials into source files, GitHub commits, screenshots, or public messages.

## 3. Configure backend environment variables

Set these runtime variables in the project settings:

| Variable | Value |
|---|---|
| `JWT_SECRET` | A cryptographically random secret of at least 32 bytes. Generate it in a trusted password manager; do not reuse the development fallback. |
| `FRONTEND_ORIGIN` | The exact Vercel origin, e.g. `https://your-project.vercel.app`, with no trailing slash. |
| `JAVA_OPTS` | Start with `-XX:MaxRAMPercentage=55 -XX:InitialRAMPercentage=15 -XX:+UseSerialGC` to constrain JVM memory on the small free instance. |

Do not manually set `DATABASE_URL` if the database addon already injects it. The app reads the provider's value automatically. The server listens on the injected `PORT` and trusts the provider's forwarded HTTPS headers.

## 4. Deploy and verify the API

1. Trigger the first deployment.
2. Open the build and runtime logs. Confirm Java 21 is selected and the service starts without an out-of-memory error.
3. Set the health check path to `/actuator/health` if the platform asks for one.
4. Open `https://YOUR-PROJECT-SLUG.ethiodeploy.app/actuator/health`.
5. Continue only if the endpoint returns HTTP 200 and a healthy status. Actuator health includes the database check when the datasource is configured.

If the service repeatedly exceeds the startup timeout or memory limit, stop here. Do not upgrade. We will need another genuinely free-compatible architecture or a lighter backend build.

## 5. Connect Vercel

1. Import the same GitHub repository into Vercel.
2. Set **Root Directory** to `frontend` and framework to Next.js.
3. Add `NEXT_PUBLIC_API_URL=https://YOUR-PROJECT-SLUG.ethiodeploy.app/api/v1` for the Production environment.
4. Deploy the frontend.
5. Copy the exact Vercel origin (scheme + hostname only) into EthioDeploy's `FRONTEND_ORIGIN` variable and redeploy the backend if you changed it.

## 6. Functional verification

Using a test account and a public endpoint you own or are authorized to monitor, verify:

- Registration and login.
- Creating and listing a monitor.
- Manual health check and persisted check history.
- Incident open/recovery behavior.
- Dashboard analytics.
- Browser Network tab has no CORS or failed API requests.

## Important limitations and security boundary

- The Free web service sleeps after 30 minutes without inbound traffic. Scheduled checks stop while the process is asleep and resume only after it wakes. This is not continuous monitoring.
- The published free backend allowance is only 256 MB RAM and half a CPU. The API may fail to start or may be terminated under memory pressure; this must be measured, not assumed.
- The free database is small (512 MB). Do not store important or sensitive production data there without independent backups.
- Application-level URL/DNS validation is not a complete SSRF defence. Network-level egress restrictions and connection-time destination validation are still required before exposing this service to untrusted users.
- A passing CI build is not proof of a live deployment. Record the deployed URL and actual runtime test results only after they are observed.
- No paid plan, trial, card, or billing setup is part of this guide.
