# CivicAI deployment guide (existing Render service)

This repository is intended to update the existing Render service, not create a second main website.

## Main web service

In the existing Render service `civicai-backend-ii43` (currently expected at `https://civicai-backend-ii43.onrender.com`):

- Runtime: Docker
- Root directory: blank / repository root
- Dockerfile path: `./Dockerfile`
- Docker build context: repository root
- Health check path: `/api/health`
- Branch: `main`

Set these environment variables in Render (do not commit their values):

- `SPRING_PROFILES_ACTIVE=mysql`
- `SPRING_DATASOURCE_URL` — TiDB JDBC URL including TLS verification and database `civicaidb`
- `SPRING_DATASOURCE_USERNAME` — TiDB username
- `SPRING_DATASOURCE_PASSWORD` — TiDB password
- `JWT_SECRET` — a unique base64-encoded secret made from at least 32 cryptographically random bytes
- `AI_SERVICE_URL` — HTTPS URL of the separate AI service
- `AI_SERVICE_TOKEN` — long random shared token; configure the identical value on the AI service and the backend
- `UPLOAD_DIR=/app/uploads`
- `REQUIRE_REMOTE_STORAGE=true`
- `SUPABASE_URL`
- `SUPABASE_SERVICE_ROLE_KEY` — server-side only; never put this in Angular
- `SUPABASE_BUCKET=civicai-media`
- `SUPABASE_PUBLIC_BASE_URL`
- `SUPER_ADMIN_NAME`, `SUPER_ADMIN_EMAIL`, `SUPER_ADMIN_MOBILE`, `SUPER_ADMIN_PASSWORD` — required only if the existing database has no Super Admin. Use a one-time strong password of at least 16 characters, sign in, then change it in the Super Admin screen. Remove the bootstrap password variables after account creation.

## AI service

Create a separate Render web service from the same repository with root directory `civicai-ai-service`, Docker runtime and Dockerfile path `Dockerfile`. Set its health check path to `/health`. Set the same strong random `AI_SERVICE_TOKEN` on both services. Copy its HTTPS service URL into `AI_SERVICE_URL` on the main backend service. The public-facing citizen and admin website remains the main backend URL.

## Supabase Storage

Create a bucket named `civicai-media`. The current frontend renders uploaded evidence through public image URLs, so configure the bucket for public reads. Keep uploads restricted to the backend service role key. Configure file size and MIME validation at the application layer (JPEG, PNG and WebP, maximum 5 MB). For a real public-sector deployment, use private storage with short-lived signed URLs instead.

## TiDB safety

The application uses Hibernate `ddl-auto=update`; it is intended to add compatible schema changes. Back up TiDB before deploying. Never switch to `create`, `create-drop`, or drop existing tables. The cloud profile does not create sample users or fabricated complaints. If the database has no departments/categories, the initializer creates only reference departments/categories.

## Deployment sequence

1. Back up the GitHub repository and TiDB database.
2. Review the changes and run local builds/tests.
3. Push the updated repository to the existing `main` branch.
4. Configure the AI service and storage environment variables.
5. Deploy the existing Render main service.
6. Open `/api/health`, the landing page, citizen login and admin login.
7. Test one citizen complaint from submission through department resolution and citizen verification.

Render free services may sleep after inactivity. The default container filesystem is ephemeral; set up Supabase Storage before accepting real evidence uploads.
