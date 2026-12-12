# Visions EMS — Nonprofit Education Management Platform

A production-quality education management platform built for nonprofit organizations operating after-school learning centres in underserved rural communities, inspired by the **Visions Global Empowerment India** partner engagement (Tamil Nadu after-school centres).

> **Note:** This repository is an independent, from-scratch implementation. All sample seed data included for local development consists of entirely fictional profiles and should never be presented as real operational metrics.

---

## Key Capabilities

- **Role-Based Access Control (Backend-Enforced):**
  - **Admin:** Manage users, centres, classes, volunteers, student registrations, organization-wide analytics, audit logs, and CSV exports.
  - **Volunteer:** Access only assigned education centres, mark daily/bulk attendance, record assessment scores and observations, view permitted centre analytics, and export permitted CSV reports.
  - **Student:** Personal dashboard, attendance history, monthly attendance %, academic progress, assessment feedback, and personal profile.
- **Core Modules:**
  - JWT access tokens + rotating SHA-256 hashed refresh tokens stored in MongoDB with TTL expiry.
  - Sliding-window rate limiting on authentication endpoints (`/api/v1/auth/login`, `/api/v1/auth/refresh`).
  - Automatic `VGE-YYYY-XXXX` student ID and `VOL-YYYY-XXX` volunteer ID generation.
  - Duplicate attendance prevention via `(studentId, date)` unique MongoDB compound index + idempotent bulk class roll call.
  - Live analytics powered by MongoDB aggregation pipelines.
  - UTF-8 CSV exports (with spreadsheet formula-injection sanitization) for attendance, student directory, and academic progress.
- **Low-Resource Environment Optimizations:**
  - Server-side pagination across directories, logs, and histories.
  - Gzip HTTP compression on API & Nginx static assets.
  - TanStack Query caching, clear loading/empty/retry error states, offline detection banner, and responsive mobile card views for tables.

---

## Architecture & Project Structure

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for the full MongoDB schema, index list, RBAC matrix, and REST API specification.

```text
EMS/
├── backend/                  # Java 21 + Spring Boot 3 + Spring Security + MongoDB
│   ├── src/main/java/org/visions/ems/
│   │   ├── config/           # Mongo auditing, OpenAPI, SeedDataRunner
│   │   ├── controller/       # Thin REST controllers
│   │   ├── dto/              # Validated request/response Java records
│   │   ├── entity/           # MongoDB @Document models & compound indexes
│   │   ├── exception/        # Global @RestControllerAdvice & ApiError
│   │   ├── repository/       # Spring Data MongoDB repositories
│   │   ├── security/         # JWT, BCrypt, rate limiter, AccessScopeService
│   │   ├── service/          # Business logic & MongoTemplate aggregations
│   │   └── util/             # CodeGenerator, CsvExportUtil, LogSanitizer
│   ├── src/test/java/        # Unit, service, security, and MockMvc integration tests
│   └── Dockerfile
├── frontend/                 # React 18 + TypeScript + Vite + Tailwind CSS
│   ├── src/
│   │   ├── assets/
│   │   ├── components/       # DataTable, Charts, Modal, StateViews, ProtectedRoute
│   │   ├── context/          # AuthContext
│   │   ├── hooks/            # useOnlineStatus
│   │   ├── layouts/          # DashboardLayout (Sidebar, Topbar, Notifications)
│   │   ├── pages/            # All 13 application pages
│   │   ├── services/         # Axios interceptor + typed emsApi
│   │   └── utils/            # Types, formatters, CSV blob download
│   ├── nginx.conf
│   └── Dockerfile
├── .github/workflows/ci.yml  # GitHub Actions CI (Backend + Frontend)
├── docker-compose.yml        # MongoDB + Backend + Nginx Frontend
└── .env.example              # Environment variable template
```

---

## Development Sample Login Credentials

When `SEED_ENABLED=true` (enabled by default in local dev) and the database is empty, `SeedDataRunner` creates fictional Tamil Nadu centres, batches, volunteers, students, attendance logs, and academic progress records:

| Role | Email | Password | Scope |
|---|---|---|---|
| **Admin** | `admin@visions-ems.org` | `Admin@2026` | Organization-wide |
| **Volunteer** | `kavitha.n@visions-ems.org` | `Volunteer@2026` | Tiruvannamalai & Vellore hubs |
| **Volunteer** | `arjun.m@visions-ems.org` | `Volunteer@2026` | Villupuram & Cuddalore hubs |
| **Student** | `divya.s@student.visions-ems.org` | `Student@2026` | Personal portal |
| **Student** | `karthik.r@student.visions-ems.org` | `Student@2026` | Personal portal |

---

## Running Locally

### Option 1: Docker Compose (Recommended)
1. Copy `.env.example` to `.env` and set a strong `JWT_SECRET` for non-local use.
2. Start the full stack:
   ```bash
   docker compose up --build
   ```
3. Access:
   - Frontend: `http://localhost:3000`
   - Backend API: `http://localhost:8080`
   - Swagger OpenAPI UI: `http://localhost:8080/swagger-ui.html`

### Option 2: Local Dev Processes
**Prerequisites:** Java 21, Maven 3.9+, Node.js 20+, MongoDB 7/8.

1. Start MongoDB on `localhost:27017`.
2. Start the backend:
   ```bash
   cd backend
   mvn spring-boot:run
   ```
3. Start the frontend:
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
4. Open `http://localhost:5173`.

---

## Running Tests

### Backend (Unit + Security + Full MockMvc Integration Tests)
Requires MongoDB running on `localhost:27017` (uses isolated `visions_ems_test` database):
```bash
cd backend
mvn test
```

### Frontend (Typecheck + Production Build + Vitest)
```bash
cd frontend
npm run build
npm test
```
