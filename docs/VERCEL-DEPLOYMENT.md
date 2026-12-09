# Deploy the API PULSE frontend to Vercel

Vercel hosts the Next.js frontend. It does **not** host the Spring Boot API or PostgreSQL database. The backend and database must be deployed separately before authenticated dashboard features can work.

## 1. Deploy the backend and database first

Deploy the Spring Boot service from `backend/` to a Java/Docker-capable host and provision PostgreSQL 17. Configure these backend environment variables:

| Variable | Required value |
|---|---|
| `DATABASE_URL` | JDBC URL, e.g. `jdbc:postgresql://HOST:5432/DATABASE` |
| `DATABASE_USERNAME` | Database username |
| `DATABASE_PASSWORD` | Strong database password |
| `JWT_SECRET` | Cryptographically random secret of at least 32 bytes |
| `FRONTEND_ORIGIN` | Exact deployed Vercel origin, e.g. `https://your-project.vercel.app` |
| `SERVER_PORT` | Use the port required by the hosting provider, if it injects one |

The backend health endpoint is `/actuator/health`. Confirm it returns a healthy status before deploying the frontend.

**Important:** the monitoring service makes outbound HTTP requests to user-submitted URLs. The current application-level DNS validation is not a complete defence against DNS rebinding. Do not expose this MVP to untrusted users or treat it as production-hardened until network-level egress restrictions and connection-time destination validation are implemented.

## 2. Deploy the frontend to Vercel

1. Push this repository to GitHub.
2. In Vercel, import the repository.
3. Set **Root Directory** to `frontend`.
4. Framework preset: **Next.js**.
5. Build command: `npm run build` (default).
6. Install command: `npm install` (default).
7. Add this environment variable for Production, Preview, and Development as appropriate:

   `NEXT_PUBLIC_API_URL=https://YOUR-BACKEND-HOST/api/v1`

   Replace the value with the real public backend URL. Do not include a trailing slash.
8. Deploy.

`NEXT_PUBLIC_API_URL` is a public build-time variable. It must contain only the public API base URL, never credentials or secrets.

## 3. Verify the deployed application

- Open the Vercel deployment and confirm the sign-in/register screen loads.
- Register a test account with a unique email and a password of at least 12 characters.
- Add a public HTTPS endpoint that you own or are authorized to monitor.
- Trigger a manual check and confirm the status, response time and check history update.
- Confirm the backend CORS allowlist matches the exact Vercel origin.
- Inspect browser Network/Console output for failed API requests and CORS errors.

## 4. Preview deployments

Vercel preview deployments use different hostnames. The backend CORS configuration currently accepts one origin. For preview testing, either temporarily set `FRONTEND_ORIGIN` to the exact preview origin or implement an explicit, tightly scoped allowlist of trusted preview origins. Do not use a wildcard origin with authenticated requests.

## Current deployment boundary

The frontend can be deployed independently, but the app is not functionally usable until the backend API and PostgreSQL are reachable over HTTPS and the environment variables above are configured.
