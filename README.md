# CivicAI — AI-Powered Citizen Issue Reporting & Resolution Management Platform

![CivicAI Platform](https://img.shields.io/badge/CivicAI-v1.0.0-blue.svg)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.3-brightgreen.svg)
![Angular](https://img.shields.io/badge/Angular-20-red.svg)
![FastAPI](https://img.shields.io/badge/FastAPI-0.100+-teal.svg)
![Python](https://img.shields.io/badge/Python-3.12-yellow.svg)
![Java](https://img.shields.io/badge/Java-17-orange.svg)
![Docker](https://img.shields.io/badge/Docker-Ready-blue.svg)

**CivicAI** is an intelligent, full-stack civic issue reporting and resolution platform that empowers citizens to report civic problems through text or voice, and equips municipal departments with automated AI classification, priority scoring, duplicate detection, and end-to-end resolution tracking.

---

## 🌟 Key Features

### 👤 Citizen Portal
* **Multimodal Issue Reporting**: Report issues via standard web forms or browser-based speech recognition (supported Chrome/Edge browsers and microphone permission required).
* **Smart Auto-Filling**: The Python service applies explainable keyword-based NLP rules to suggest category, department, location clues and contact information from the description.
* **Photo Proof**: Upload evidence photos with issue reports and inspect before/after photos upon resolution.
* **Real-Time Issue Tracking**: Monitor status updates from `SUBMITTED` → `IN_PROGRESS` → `RESOLVED`.
* **Citizen Verification**: Verify resolution quality or reopen/dispute resolved complaints.

### 🏢 Department Admin Portal
* **Automated Routing**: Complaints automatically assigned to the responsible department (Electrical, Roads, Water, Sanitation, Public Safety, Environment).
* **Prioritized Queue**: Criticality engine calculates priority scores (Low, Medium, High, Critical) based on public safety hazards.
* **Duplicate Detection**: TF-IDF & Cosine Similarity detect cluster complaints and prevent redundant dispatching.
* **Resolution Workflow**: Upload resolution evidence photos, submit remarks, and mark complaints as resolved.

### 🛡️ Super Admin Portal
* **Civic Analytics**: Live metrics across departments, resolution rates, average resolution time, and satisfaction scores.
* **Hotspot & Trend Detection**: Geographic tracking of recurring infrastructure issues.
* **Audit & Moderation**: Risk scoring, spam detection, complaint flagging, and user management.

---

## 🏗️ Repository Architecture

This repository is structured as a modular monorepo containing three core services:

```
civicai/
├── civicai-backend/           # Spring Boot 3.2.3 REST API & Unified Static SPA Host
│   ├── src/main/java/         # Java 17 backend source code
│   │   └── com/civicai/       # Controllers, Entities, Services, Security, Repositories
│   ├── src/main/resources/    # Configuration (application.properties, application-mysql.properties)
│   │   └── static/            # Pre-compiled Angular production SPA bundle
│   ├── Dockerfile             # Multi-stage Maven + Temurin JDK 17 Dockerfile
│   └── pom.xml                # Maven project definition
│
├── civicai-frontend/          # Angular 17 Standalone SPA
│   ├── src/app/               # Pages, Components, Guards, Models, and Services
│   ├── src/environments/      # Environment configurations (relative /api pathing)
│   ├── Dockerfile             # Standalone Nginx Dockerfile
│   ├── nginx.conf             # Nginx reverse proxy configuration
│   ├── proxy.conf.json        # Dev proxy configuration
│   └── package.json           # Angular npm dependencies
│
├── civicai-ai-service/        # Python FastAPI Microservice
│   ├── main.py                # AI routing, deduplication, NLP extraction, priority engine
│   ├── requirements.txt       # Python dependencies (FastAPI, Uvicorn, Scikit-learn, Pydantic)
│   └── Dockerfile             # Python 3.12-slim Dockerfile
│
├── Dockerfile                 # Root multi-stage build: Angular + Spring Boot unified web app
├── render.yaml                # Render deployment environment template (secrets entered manually)
├── docker-compose.yml         # Multi-service container orchestration (MySQL, AI Service, Backend)
├── .env.example               # Environment variables configuration template
├── .gitignore                 # Comprehensive repository ignore rules
└── README.md                  # Project documentation
```

---

## 🚀 Quick Start & Local Execution

You can run CivicAI using either **Docker Compose** (one command) or **Local Native Execution**.

### Option A: One-Command Docker Run (Recommended)

Requires [Docker Desktop](https://www.docker.com/).

```bash
# Clone the repository
git clone https://github.com/your-username/civicai.git
cd civicai

# Start all services (MySQL, FastAPI AI Service, Spring Boot Full-Stack)
docker-compose up --build
```

Access the application:
* **Main Web Platform (Full-Stack)**: [http://localhost:8080](http://localhost:8080)
* **FastAPI AI Docs**: [http://localhost:8000/docs](http://localhost:8000/docs)

---

### Option B: Unified Single-Port Execution (Native)

The root `Dockerfile` builds Angular and packages its production bundle into the Spring Boot JAR. Spring Boot serves both the REST APIs and Angular frontend from port `8080`.

#### 1. Start Python AI Microservice
```bash
cd civicai-ai-service
pip install -r requirements.txt
python main.py
# Runs on http://localhost:8000
```

#### 2. Start Spring Boot Backend
```bash
cd civicai-backend
mvn spring-boot:run
# Runs on http://localhost:8080 (Uses in-memory H2 database with seed data)
```

Open your browser to: **`http://localhost:8080`**

---

### Option C: Development Mode (Live Frontend Reload)

If actively modifying Angular components:

```bash
# In a 3rd terminal:
cd civicai-frontend
npm install
npm start
# Runs on http://localhost:4200 (proxies /api to http://localhost:8080)
```

---

## 🔐 Local Demo Data and Production Safety

Local development (`dev` profile) and the supplied disposable Docker Compose setup can initialize demonstration accounts and sample complaints for evaluation. The `mysql` and `prod` profiles do not create predictable administrator accounts or fabricated complaints unless `CIVICAI_SEED_DEMO_DATA=true` is explicitly set; never set that flag in production. Provision production administrators through a secure administrative process and set a unique `JWT_SECRET` in the hosting environment. Never use sample passwords in production.

Local-only demo accounts (available after a fresh `dev` or Docker Compose database seed):

| Role | Login | Password |
|---|---|---|
| Super Admin | `admin@example.com` | `admin123` |
| Department Admin | `electrical@example.com` | `admin123` |
| Roads Admin | `roads@example.com` | `admin123` |
| Water Admin | `water@example.com` | `admin123` |
| Sanitation Admin | `sanitation@example.com` | `admin123` |
| Citizen | `Ramesh Kumar` + `9876543210` | No password or OTP |

These demo credentials are deliberately weak and must never be used in production. Existing TiDB records from an earlier deployment are not deleted or rewritten automatically; change every previously seeded administrator password before sharing the live URL.

Citizen name + mobile login is a convenience for an academic demonstration, not strong identity verification. Anyone who knows those details may impersonate a citizen. A real public-service deployment should use a verified authentication factor.

---

## ⚙️ Environment Variables & Cloud Configuration

Copy `.env.example` to `.env` when deploying to production:

```env
# Application Ports
PORT=8080
AI_SERVICE_URL=http://ai-service:8000

# Active Database Profile (dev for H2, mysql for Cloud MySQL)
SPRING_PROFILES_ACTIVE=mysql
SPRING_DATASOURCE_URL=jdbc:mysql://your-db-host:3306/civicai_db?useSSL=true&serverTimezone=UTC
SPRING_DATASOURCE_USERNAME=civic_user
SPRING_DATASOURCE_PASSWORD=your_strong_password

# JWT Security
JWT_SECRET=base64_encoded_random_secret_at_least_32_bytes
JWT_EXPIRATION_MS=86400000

# File Storage & CORS
UPLOAD_DIR=/app/uploads
CORS_ALLOWED_ORIGINS=https://your-civicai-domain.com
```

---

## 📡 API Overview

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/auth/citizen/register` | Register citizen using name, mobile and residential address |
| `POST` | `/api/auth/citizen/login` | Citizen login using name and registered mobile |
| `POST` | `/api/auth/login` | Secure administrator login using identifier and password |
| `POST` | `/api/auth/change-password` | Change an authenticated administrator password |
| `GET` | `/api/categories` | Retrieve 15 civic issue categories |
| `GET` | `/api/departments` | Retrieve 7 municipal departments |
| `POST` | `/api/complaints` | Submit new civic complaint with photo |
| `POST` | `/api/complaints/voice-process` | Process voice recording |
| `POST` | `/api/complaints/check-duplicate` | Check similarity against existing complaints |
| `GET` | `/api/complaints/my` | Retrieve logged-in citizen's complaints |
| `GET` | `/api/complaints/department` | Retrieve department queue |
| `PUT` | `/api/complaints/{id}/status` | Update complaint status |
| `POST` | `/api/complaints/{id}/resolve` | Submit resolution remarks & after-photo |
| `POST` | `/api/complaints/{id}/verify` | Citizen verification / dispute feedback |
| `GET` | `/api/analytics/department` | Data-derived department analytics |
| `GET` | `/api/notifications` | Notifications belonging to the authenticated user |
| `PUT` | `/api/notifications/{id}/read` | Mark an owned notification as read |
| `GET` | `/api/health` | Backend health check |

---

## 📄 License
This project is licensed under the Apache 2.0 License.

## Production Deployment Notes

1. In the existing Render web service, set the Dockerfile path to `./Dockerfile` and Docker build context to the repository root.
2. Set `SPRING_PROFILES_ACTIVE=mysql`, `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, and a unique base64-encoded `JWT_SECRET` (at least 32 random bytes before base64 encoding). Never use the development default secret in production.
3. Deploy the Python service from the `civicai-ai-service` directory as a separate Render service, then set the backend `AI_SERVICE_URL` to its HTTPS URL. The citizen-facing site remains the Spring Boot/Angular URL.
4. Create a Supabase Storage bucket named `civicai-media` and configure `SUPABASE_URL`, `SUPABASE_SERVICE_ROLE_KEY`, `SUPABASE_BUCKET`, `SUPABASE_PUBLIC_BASE_URL`, and `REQUIRE_REMOTE_STORAGE=true` in the backend. The bucket must be configured for public object reads because the current UI displays evidence images using public URLs. Keep the service-role key only on the backend.
5. Confirm the TiDB database already contains its current tables and records before deployment. Hibernate uses `ddl-auto=update`; do not use `create`, `create-drop`, or reset the database.
6. The simplified citizen name + mobile login is intentionally weak and is suitable only for a controlled academic demonstration, not a real government identity system.
7. The Python speech-to-text endpoint does not fabricate transcripts. The browser voice form uses the browser Web Speech API; browser support and microphone permissions are required. If unsupported, use the text form.

The `render.yaml` file is a configuration template. Review it against the existing Render service before applying it; do not use it to create a duplicate main web service.

### Voice reporting note

Voice input currently uses the browser Web Speech API for speech recognition. This requires a supported browser and microphone permission; speech recognition may be processed by the browser vendor. If it is unavailable, citizens can use the text form. The Python `/transcribe` endpoint deliberately returns an unavailable response until a real server-side speech-to-text provider is configured; it never fabricates a transcript.
