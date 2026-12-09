# API Pulse — Free deployment (Koyeb + Neon + Vercel)

This guide keeps the existing Java/Spring Boot API and Next.js frontend. It does not replace the application architecture.

## Free-tier constraints

- Koyeb Free provides one web service with 512 MB RAM, 0.1 vCPU and 2 GB SSD. It sleeps after one hour without traffic. It is suitable for a prototype/demo, not production-grade continuous monitoring.
- Neon Free provides PostgreSQL with a monthly compute allowance and scales database compute to zero after inactivity. The first database query can incur a cold-start delay.
- Do not select a paid instance, paid database plan, trial, or add a payment method. Stop if a dashboard asks for payment details to continue.

## 1. Create the Neon PostgreSQL database

1. Create a Neon account and a new PostgreSQL project on the Free plan.
2. Choose a region close to the Koyeb region where possible.
3. Create/use the default database and role.
4. In the Connect dialog, enable connection pooling and copy the pooled host, database name, role/user name, and password. Do not commit these credentials or send them in chat.
5. The backend expects a JDBC URL, not the raw postgresql:// URI. Build it as:

   jdbc:postgresql://<POOLED_HOST>/<DATABASE_NAME>?sslmode=require

   Store the host/database URL in DATABASE_URL, the role in DATABASE_USERNAME, and the password in DATABASE_PASSWORD.

The repository contains Flyway migration V1__initial_schema.sql. Set FLYWAY_ENABLED=true for the first deployment to create the schema in the new Neon database. Keep JPA_DDL_AUTO=none.

## 2. Create the Koyeb backend service

Create a Web Service from GitHub:

- Repository: manyusialphonce/api-pulse
- Branch: main
- Work directory: backend
- Builder: Dockerfile
- Dockerfile path (relative to work directory): Dockerfile
- Instance: Free
- Region: Frankfurt (if available)
- Exposed port: 3000, protocol HTTP
- Public route: / to port 3000

Configure an HTTP health check on port 3000:

- Path: /healthz
- Method: GET
- Grace period: 180 seconds
- Timeout: 10 seconds
- Interval: 30 seconds
- Restart limit: 3

The grace period gives Spring Boot more time to finish startup on the small free CPU. It does not fix memory exhaustion or application startup exceptions.

## 3. Koyeb environment variables

Add these in the Koyeb service settings. Mark passwords/secrets as secret values.

| Variable | Value |
| --- | --- |
| PORT | 3000 |
| DATABASE_URL | jdbc:postgresql://<POOLED_HOST>/<DATABASE_NAME>?sslmode=require |
| DATABASE_USERNAME | Neon role/user |
| DATABASE_PASSWORD | Neon role password |
| JWT_SECRET | Reuse the existing secret if preserving existing user sessions is required; otherwise use a new random secret of at least 32 bytes. Never commit it. |
| FRONTEND_ORIGIN | Exact Vercel frontend origin, e.g. https://your-app.vercel.app |
| FLYWAY_ENABLED | true for the first deployment to the empty Neon database |
| JPA_DDL_AUTO | none |
| DB_POOL_MAX | 3 |
| DB_POOL_MIN | 0 |
| JAVA_OPTS | -XX:ActiveProcessorCount=1 -XX:+UseSerialGC -XX:MaxRAMPercentage=45.0 -XX:MaxMetaspaceSize=160m -XX:ReservedCodeCacheSize=32m -XX:MaxDirectMemorySize=32m -Xss256k |

The JVM limits are a conservative starting point for a 512 MB instance. Monitor memory and logs; if the process is killed or throws an out-of-memory error, the free instance is too small for this Spring Boot workload.

After the first successful migration, set FLYWAY_ENABLED=false for subsequent normal deployments unless a new migration is intentionally being applied.

## 4. Connect Vercel to the API

In the Vercel frontend project, set:

    NEXT_PUBLIC_API_URL=https://<KOYEB_SERVICE_DOMAIN>/api/v1

Redeploy the frontend after changing the variable. Set Koyeb's FRONTEND_ORIGIN to the exact deployed Vercel origin (no trailing slash).

## 5. Verification checklist

Do not switch traffic or delete the old EthioDeploy database until all checks pass:

1. Koyeb deployment status is Healthy.
2. https://<KOYEB_SERVICE_DOMAIN>/healthz returns HTTP 200 and {"status":"UP"}.
3. Logs show the Flyway migration completed and the Spring Boot application started.
4. Authentication endpoints respond correctly.
5. Create a test account and a test monitor; verify database persistence after a service restart.
6. Verify monitor checks, incident creation/resolution, dashboard analytics, and CORS from the Vercel origin.
7. Only after successful verification decide whether any existing EthioDeploy database records need exporting/importing. Do not delete the old database as part of the initial cutover.

## Operational limitations

Koyeb Free scales the backend to zero after inactivity, so scheduled monitoring pauses while the service sleeps and the first request can be slow. Neon Free also scales database compute to zero when idle. This deployment is a free prototype/demo environment, not a continuously available production monitoring service.
