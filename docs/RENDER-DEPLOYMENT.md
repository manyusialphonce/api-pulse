# Deploy API PULSE backend to Render Free

This repository includes a Render Blueprint at `/render.yaml`. It provisions:

- A Spring Boot API built from `backend/Dockerfile`.
- A PostgreSQL database.
- A generated JWT signing secret.
- The API health-check path: `/actuator/health`.

## 1. Create the Render Blueprint

1. Sign in to [Render](https://render.com/).
2. Open the Render Dashboard and choose **New → Blueprint**.
3. Connect the GitHub account that can access `manyusialphonce/api-pulse`.
4. Select the `api-pulse` repository and the `main` branch.
5. Render reads `render.yaml`. Review the resources and keep both the API and database on the **Free** plan for this demo.
6. When prompted for `FRONTEND_ORIGIN`, enter the exact Vercel frontend origin if it already exists (for example, `https://your-project.vercel.app`). If Vercel has not been deployed yet, use a temporary placeholder and update this variable after deployment.
7. Apply the Blueprint and wait for the database and API deploys to finish.

The API and database are configured for the Singapore region to keep them in the same Render region and reduce network latency from Tanzania. Render internal database connectivity is used.

## 2. Verify the backend

Open the API's Render URL and visit:

`https://YOUR-API.onrender.com/actuator/health`

The endpoint should return a healthy status. Do not proceed to frontend integration until the service is healthy.

## 3. Connect the Vercel frontend

In the Vercel project settings, set this environment variable for the relevant deployment environments:

`NEXT_PUBLIC_API_URL=https://YOUR-API.onrender.com/api/v1`

Replace the example hostname with the actual Render service hostname, without a trailing slash, then redeploy the frontend.

In Render, update `FRONTEND_ORIGIN` to the exact Vercel origin (scheme + hostname only, no path), save, and redeploy the API if required.

## Free-tier limitations

- Render Free web services spin down after 15 minutes without inbound traffic and can take about one minute to wake up.
- Free Render Postgres has 1 GB storage, no backups, and expires 30 days after creation. After expiry, there is a 14-day upgrade grace period before deletion.
- Free services may restart and are not intended for production workloads.
- Do not store important or irreplaceable user data in this demo database. Export anything you need before the expiry date.

Official references:
- [Render Blueprint specification](https://render.com/docs/blueprint-spec)
- [Render free instance limitations](https://render.com/docs/free)

## Security boundary

The generated JWT secret is managed by Render and must not be copied into source control. The application still has documented MVP security limitations, including incomplete SSRF protection for user-submitted monitor URLs. Keep this deployment for controlled demonstrations and testing; do not expose it as a production monitoring service for untrusted users until the documented hardening work is completed.
