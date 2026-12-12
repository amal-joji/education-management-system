# Visions EMS — System Architecture & API Specification

## 1. Overview
**Visions EMS** is a production-quality Education Management Platform designed for **Visions Global Empowerment India** to manage after-school learning centres in rural Tamil Nadu. It prioritizes:
- **Strict backend RBAC** (`ADMIN`, `VOLUNTEER`, `STUDENT`) enforced via Spring Security & service-layer scope checks.
- **Data minimization & student privacy** (sensitive guardian fields restricted to authorized roles; no secrets or PII in logs).
- **Low-resource resilience** (paginated endpoints, compressed/lightweight frontend bundle, TanStack Query caching with stale-while-revalidate, mobile-friendly card/table fallbacks, clear offline/retry states).
- **Real database aggregations** (MongoDB aggregation pipelines for attendance, enrollment, centre-wise, and subject-wise analytics).

---

## 2. System Architecture

```
+---------------------------+        HTTPS / REST (JSON + CSV)       +-------------------------------+
|   React + Vite Frontend   | -------------------------------------> |  Spring Boot 3 (Java 21) API  |
|  Tailwind, TanStack Query | <------------------------------------- |  Spring Security + JWT + RBAC |
|  Recharts, Lucide Icons   |   Access Token (Bearer) + Refresh      +---------------+---------------+
+---------------------------+                                                        |
                                                                     Spring Data MongoDB + Aggregations
                                                                                     |
                                                                     +---------------v---------------+
                                                                     |          MongoDB 7/8/9        |
                                                                     |  Indexed Collections & TTL    |
                                                                     +-------------------------------+
```

---

## 3. MongoDB Collections & Indexes

| Collection | Purpose | Key Indexes |
|---|---|---|
| `users` | Auth credentials, role, active state, language | `email` (unique) |
| `refresh_tokens` | Rotatable opaque refresh tokens (SHA-256 hashed) | `tokenHash` (unique), `userId`, `expiresAt` (TTL `0s`) |
| `education_centres` | Learning centres in Tamil Nadu districts | `code` (unique), `district`, `active` |
| `classes` | Grade/batch groups within a centre | `code` (unique), `centreId` |
| `students` | Student enrollment, centre/class links, status | `studentCode` (unique), `userId` (unique sparse), `centreId`, `classId`, `enrollmentStatus` |
| `volunteers` | Volunteer profiles, assigned centres/classes | `volunteerCode` (unique), `userId` (unique), `assignedCentreIds` |
| `attendance` | Daily attendance records (`PRESENT`, `ABSENT`, `LATE`) | `(studentId, date)` (unique), `(centreId, date)`, `(classId, date)` |
| `assessments` | Subject assessments per centre/class | `centreId`, `classId`, `assessmentDate`, `subject` |
| `student_progress` | Subject scores, proficiency, volunteer observations | `studentId`, `centreId`, `subject`, `recordedDate`, `(studentId, assessmentId)` |
| `notifications` | User/role notifications | `recipientUserId`, `targetRole`, `createdAt` |
| `activity_logs` | Audit trail for administrative & academic actions | `actorUserId`, `action`, `createdAt` |

---

## 4. Role-Based Access Matrix

| Capability | ADMIN | VOLUNTEER | STUDENT |
|---|---|---|---|
| Manage Users & Roles | Full | No | Self settings only |
| Manage Centres & Classes | Full CRUD | Read assigned centres/classes | Read own centre/class |
| Manage Volunteers & Assignments | Full CRUD | Read own profile | No |
| Student Directory & Profiles | Full CRUD (all centres) | Read students in assigned centres | Read own profile only |
| Attendance Marking (Single & Bulk) | All centres | Assigned centres only | Read own attendance history |
| Assessments & Progress Records | All centres | Assigned centres only | Read own progress & assessments |
| Analytics Dashboard | Organization-wide | Scoped to assigned centres | Personal attendance & progress stats |
| CSV Reports Export | All centres/filters | Assigned centres only | No |
| Activity Audit Logs | Full | Own/assigned activity | No |

---

## 5. REST API Contract (`/api/v1`)

### Auth (`/api/v1/auth`) — Rate-limited
- `POST /login` — Authenticate with email/password -> `{ accessToken, refreshToken, tokenType, expiresIn, user }`
- `POST /refresh` — Rotate refresh token -> `{ accessToken, refreshToken, ... }`
- `POST /logout` — Revoke refresh token
- `GET /me` — Current authenticated user profile
- `PUT /me/settings` — Update current user profile preferences (name, phone, preferredLanguage)
- `POST /me/change-password` — Change current user password (verifies old password)

### Users (`/api/v1/users`) — `ADMIN`
- `GET /` — Paginated list of users (filter by role, search)
- `POST /` — Create user (admin/staff/volunteer/student account)
- `PATCH /{id}/status` — Activate/deactivate user

### Centres & Classes (`/api/v1/centres`, `/api/v1/classes`)
- `GET /centres` — Paginated/list centres (scoped for volunteer)
- `POST /centres`, `PUT /centres/{id}`, `DELETE /centres/{id}` — `ADMIN`
- `GET /classes` — List classes (filter by `centreId`)
- `POST /classes`, `PUT /classes/{id}`, `DELETE /classes/{id}` — `ADMIN`

### Volunteers (`/api/v1/volunteers`)
- `GET /` — Paginated volunteers (`ADMIN`) or own profile (`VOLUNTEER` via `/me`)
- `GET /me` — Current volunteer profile (`VOLUNTEER`)
- `POST /` — Register volunteer + user account (`ADMIN`)
- `PUT /{id}` — Update volunteer & centre/class assignments (`ADMIN`)

### Students (`/api/v1/students`)
- `GET /` — Paginated, searchable (`q`, `centreId`, `classId`, `status`)
- `GET /me` — Current student profile (`STUDENT`)
- `GET /{id}` — Student detail (enforces centre assignment for `VOLUNTEER`, self-check for `STUDENT`)
- `POST /` — Register student (`ADMIN`, auto-generates `VGE-YYYY-XXXX` code and optional login account)
- `PUT /{id}` — Update student (`ADMIN`)

### Attendance (`/api/v1/attendance`)
- `GET /` — Query attendance by `date`, `startDate`, `endDate`, `centreId`, `classId`, `studentId` (paginated)
- `POST /bulk` — Mark/upsert daily attendance for a class/centre on a date (`ADMIN`, `VOLUNTEER` in assigned centre; duplicate `studentId+date` prevented or explicitly rejected on create endpoint)
- `POST /` — Single attendance record creation (rejects duplicate `studentId+date` with `409 Conflict`)
- `PUT /{id}` — Update existing attendance status/remarks
- `GET /summary/monthly` — Monthly attendance % per student or centre

### Assessments & Progress (`/api/v1/assessments`, `/api/v1/progress`)
- `GET /assessments`, `POST /assessments`, `DELETE /assessments/{id}`
- `GET /progress` — Paginated progress entries (`studentId`, `centreId`, `classId`, `subject`)
- `POST /progress` — Record assessment score & volunteer observation
- `PUT /progress/{id}`, `DELETE /progress/{id}`

### Analytics (`/api/v1/analytics`)
- `GET /overview` — Summary metrics (total students, active volunteers, centres, today's attendance %, monthly avg)
- `GET /attendance-trends` — Daily/monthly attendance trends (MongoDB aggregation)
- `GET /centre-attendance` — Centre-wise attendance comparison
- `GET /subject-performance` — Subject-wise average scores & proficiency distribution
- `GET /enrollment-trends` — Monthly student enrollment counts

### Reports (`/api/v1/reports`)
- `GET /export/attendance` — Download CSV (`dateFrom`, `dateTo`, `centreId`, `classId`, `studentId`)
- `GET /export/students` — Download CSV (`centreId`, `classId`, `status`)
- `GET /export/progress` — Download CSV (`dateFrom`, `dateTo`, `centreId`, `classId`, `studentId`, `subject`)

### Notifications & Activity Logs (`/api/v1/notifications`, `/api/v1/activity-logs`)
- `GET /notifications` — User/role notifications
- `PATCH /notifications/{id}/read` — Mark read
- `PATCH /notifications/read-all` — Mark all read
- `GET /activity-logs` — Recent audit logs (paginated)
