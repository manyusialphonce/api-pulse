# API PULSE — GitHub repository

Repository: https://github.com/manyusialphonce/api-pulse

The source snapshot is committed directly to the `main` branch. The repository includes the Spring Boot backend, Next.js frontend, PostgreSQL migration, Docker configuration, GitHub Actions workflow, and project documentation.

## Clone

```bash
git clone https://github.com/manyusialphonce/api-pulse.git
cd api-pulse
```

## CI

GitHub Actions runs the backend Maven verification and frontend production build on pushes to `main` and pull requests. Check the repository's **Actions** tab for the actual workflow result; do not assume a successful build until the jobs complete.

## Deployment

See [`VERCEL-DEPLOYMENT.md`](VERCEL-DEPLOYMENT.md). Vercel hosts only the Next.js frontend; the Spring Boot API and PostgreSQL database must be deployed separately.
