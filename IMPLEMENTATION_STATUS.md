# CivicAI implementation status

This ZIP is an implementation update based on the uploaded `civicai-main.zip`, not a claim that every module has passed a full production build or live deployment.

## Implemented in this update

- Added citizen registration with full name, 10-digit mobile number and residential address; citizen login uses name + mobile and does not ask for a password or OTP.
- Prevented public registration from assigning department-admin or super-admin roles.
- Kept password-based administrator login and added administrator password change.
- Added in-memory authentication rate limiting and JWT expiry checks in the frontend.
- Added frontend route guards and backend role/ownership checks for complaint viewing, department queues, status changes, resolution and citizen verification.
- Restricted department administrators to their assigned department's complaint records.
- Added Super Admin endpoints and UI for listing citizens, creating department administrators, listing administrators and blocking/unblocking citizen accounts.
- Replaced hardcoded Super Admin citizen rows with database-backed records.
- Added authenticated-user notifications endpoints and a citizen dashboard notification panel.
- Replaced fixed analytics sample values with aggregates derived from complaint and resolution records; no satisfaction score is fabricated where no rating data exists.
- Added unique complaint numbers based on persisted complaint IDs.
- Added image MIME/signature validation and a 5 MB limit; added Supabase Storage REST integration for durable cloud media storage.
- Removed fabricated voice transcripts. Browser voice reporting now uses the Web Speech API when supported; server-side STT explicitly reports unavailable until a real provider is configured.
- Added optional shared-token protection between Spring Boot and FastAPI.
- Prevented cloud profiles from seeding predictable demo accounts or sample complaints; added optional first-Super-Admin bootstrap through environment variables.
- Added a root multi-stage Dockerfile that builds Angular and packages it into Spring Boot so the main website and API share one URL.
- Added backend and AI-service health endpoints and a deployment guide for the existing Render service.

## Checks completed in this workspace

- Python AI service: `compileall` passed.
- Python AI tests: 7 tests passed, covering API health, complaint classification, duplicate detection, risk scoring, configured AI-service token enforcement and no fabricated speech transcript.
- FastAPI smoke tests: health and complaint-analysis endpoints returned HTTP 200.
- Angular TypeScript syntax: 28 TypeScript files parsed with zero syntax diagnostics.
- Java source syntax scan: no Java syntax-like diagnostics were reported by `javac` parsing.
- JSON, XML and YAML configuration files are checked separately during packaging.

## Not verified here

- A full Angular production build was not run because this workspace could not resolve packages from `registry.npmjs.org` (DNS/network unavailable).
- A full Maven/Spring Boot build was not run because Maven and the Spring dependencies are not available in this workspace. The installed Java compiler alone cannot validate Spring/JPA integration.
- The application has not been connected to your live TiDB, Supabase, GitHub or Render accounts from this workspace.
- No public deployment was performed or verified. The existing URL remains the intended target, not a newly confirmed deployment.

## Required before public deployment

1. Back up the GitHub repository and TiDB database.
2. Rotate any administrator passwords from earlier demo seeding (for example the old shared `admin123` password) before sharing the site.
3. Configure a strong unique `JWT_SECRET`.
4. Deploy the FastAPI service and set the same strong `AI_SERVICE_TOKEN` on both services.
5. Configure Supabase Storage and the server-side `SUPABASE_SERVICE_ROLE_KEY`; set `REQUIRE_REMOTE_STORAGE=true` on Render.
6. Set Render's existing main service Dockerfile path to `./Dockerfile` and build context to the repository root.
7. Run the Angular and Maven builds and the full end-to-end test flow before accepting real users.

## Known academic-demo limitations

- Citizen name + mobile authentication is weak and does not verify identity. It is included only because it is the requested simplified demo flow.
- The current NLP classifier uses explainable keyword rules; duplicate detection uses TF-IDF/cosine similarity. It is not a large trained deep-learning model.
- Voice transcription relies on the browser Web Speech API. It is not a server-side Whisper model and may vary by browser, language and microphone permission.
- Supabase public bucket reads are used by the current evidence-image display. For a real government service, use private objects and short-lived signed URLs.
