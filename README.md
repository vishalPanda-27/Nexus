# NEXUS

**Workforce coordination and employee availability platform.**

NEXUS brings attendance, availability, meetings, staged project work, notifications and administration into one role-aware workspace. It has two parts. The Spring Boot backend makes every security decision. The React frontend handles display only and keeps no security state of its own.

> **Status:** Phase 0 (Foundation & Authentication), Phase 1 (Time & Meetings, Notifications), Phase 2 (Work Management) and Administration Stages 1–3 are implemented. Reports & Analytics and organization settings are **not implemented yet** (they show placeholder screens). See [Roadmap](#roadmap).

---

## Table of contents

- [Features](#features)
- [Tech stack](#tech-stack)
- [Architecture](#architecture)
- [Project structure](#project-structure)
- [Getting started](#getting-started)
- [Configuration](#configuration)
- [Scripts and commands](#scripts-and-commands)
- [Testing](#testing)
- [API reference](#api-reference)
- [Database migrations](#database-migrations)
- [Security model](#security-model)
- [Design system](#design-system)
- [Known limitations](#known-limitations)
- [Roadmap](#roadmap)

---

## Features

### Authentication and roles
- Registration for **EMPLOYEE** accounts. **MANAGER** registration requires an administrator-issued, email-bound, single-use invitation. Public **ADMIN** signup is prohibited.
- Email verification (single-use, expiring tokens) and resend verification.
- Login with optional "remember me". Short-lived JWT access tokens are kept **in browser memory only**. Refresh uses a rotating **HttpOnly cookie** with replay detection.
- Exact role dashboards: `/employee/dashboard`, `/manager/dashboard`, `/admin/dashboard`. Users are routed by their primary role (ADMIN > MANAGER > EMPLOYEE).
- Every request reloads the account and its current roles, so a disabled account or a removed role loses access immediately.

### Time workspace (`/time`)
- **Attendance:** check-in, breaks, check-out. All times are taken from the server. There is one session per work date and durations are computed on the server.
- **Summaries:** daily, weekly (starting Monday) and monthly worked/break time against the organization's daily target.
- **History:** paginated attendance history with break detail.
- **Availability:** a day/week/month calendar with AVAILABLE, UNAVAILABLE, REMOTE and LEAVE entries for today or the future. Overlapping entries are rejected.
- **Corrections:** employees can request a correction to yesterday's completed session. Administrators review it (self-review is forbidden). Approval keeps the original timestamps and the reviewer's decision.

### Meetings (`/time/meetings`)
- Calendar and list views, plus summaries (today, upcoming, pending invitations, awaiting confirmation, recently completed).
- Scheduling with IN_PERSON, VIRTUAL or HYBRID type, an agenda, location or link, and up to 50 participants. A participant directory search starts after 2 characters.
- **Conflict detection** before saving. The server also re-checks conflicts while holding row locks, which prevents double-booking.
- Participants can respond ACCEPTED, TENTATIVE or DECLINED. The organizer or an admin can edit or cancel upcoming meetings. Each meeting keeps an update history.

### Work management (`/work`)
- Managers create **multi-stage projects** (up to 20 ordered stages) and tag employees to tasks.
- **Stage locking:** the next stage stays locked until every task in the current stage is approved. Each project shows its stages as a flowchart.
- Employees start and submit their tasks, with notes and an optional link.
- Managers review submissions with a **1–5 star rating**. They either approve or request a revision, and a revision requires feedback. Self-review is forbidden.
- Overview metrics, a status board (To do, In progress, Submitted, Revision, Completed) with search, project and "mine" filters, and a personal **My Work** list.
- What people can see depends on their role. Project owners and admins see all tasks in a project. Other members see only their own assignments.

### Notifications (`/notifications` + header bell)
- Persistent notifications with these categories: MEETING, ATTENDANCE, WORK, SYSTEM.
- Unread count, mark read, mark all read, delete, and per-category preferences. Critical security notices are always delivered.
- Live updates arrive over **Server-Sent Events**, authenticated with the `Authorization` header and never with a token in the URL. When the stream drops, the app falls back to polling.
- Meeting reminders (15 minutes before start by default), with deduplication.
- Administrator announcements.

### Administration (`/administration`, ADMIN only)
- **Manager invitations:** issue an invitation valid for 24, 72 or 168 hours. The one-time code and signup link are shown **once**. You can also list, filter, paginate and revoke invitations.
- Invitation links put the code in the URL **fragment**, so it never reaches server logs. The signup page fills in the form and then removes the code from the address bar.
- **User directory:** search, role and status filters, server-side pagination and status counts. The directory is read-only.
- Every invitation is recorded in an audit log, and no tokens are stored in it.
- **Settings:** placeholder screen. No settings API exists yet.

---

## Tech stack

| Layer | Technology |
|---|---|
| Frontend framework | React 19, TypeScript, TanStack Start / Router (file-based routes), Vite |
| Data fetching | TanStack Query, Axios (`src/api/client.ts`) |
| Forms & validation | React Hook Form + Zod (auth), typed validators elsewhere |
| UI | Tailwind CSS v4, shadcn/ui (Radix primitives), lucide-react |
| Frontend tests | Vitest, Testing Library |
| Package manager | Bun (`bun.lock`, `bunfig.toml`) |
| Backend | Java 21, Spring Boot 3.5.15 (Web MVC, Security, Data JPA, Validation, Mail) |
| Auth | JJWT 0.12.6 (HMAC-signed JWT), BCrypt, HttpOnly refresh cookie |
| Database | MySQL, Flyway migrations (V1–V9), Hibernate `ddl-auto=validate` |
| API docs | springdoc-openapi 2.8.9 |
| Backend tests | JUnit 5, Spring Boot Test, Spring Security Test, Mockito |

---

## Architecture

```text
┌──────────────────────────────┐        HTTPS / JSON (ApiResponse envelope)
│  React + TanStack Start      │ ─────────────────────────────────────────┐
│  - in-memory access token    │   Authorization: Bearer <jwt>            │
│  - HttpOnly refresh cookie   │   credentials: include (auth routes)     ▼
│  - TanStack Query cache      │                          ┌────────────────────────────┐
│  - SSE via fetch + header    │ ◄──── text/event-stream ─│  Spring Boot  (/api/v1)    │
└──────────────────────────────┘                          │  Security filter chain     │
                                                          │   Origin check → rate limit│
                                                          │   → JWT → DB role reload   │
                                                          │  Feature packages:         │
                                                          │   auth, attendance,        │
                                                          │   availability, meeting,   │
                                                          │   notification, work,      │
                                                          │   administration, health   │
                                                          └─────────────┬──────────────┘
                                                                        │ JPA + Flyway
                                                                        ▼
                                                                  ┌──────────┐
                                                                  │  MySQL   │
                                                                  └──────────┘
```

Key principles:
- **Package by feature** (`com.vishal.nexus.<feature>`). Controllers delegate to transactional services.
- All endpoints live under **`/api/v1`** and return a single `ApiResponse` envelope. Errors go through `GlobalExceptionHandler`.
- Schema changes are made **only** through new Flyway files. Hibernate only validates the schema against them.
- Concurrency-sensitive writes take row locks first: attendance locks the owner row, meetings lock the participants' rows in sorted order, and work locks the project and task rows with `FOR UPDATE`. Database uniqueness constraints back these up.
- Notifications are written in the same transaction as the event that triggers them, and pushed to SSE **after commit**.

---

## Project structure

```text
.
├── backend/                         # Spring Boot application
│   ├── pom.xml
│   ├── .env.example                 # local example environment
│   └── src/
│       ├── main/java/com/vishal/nexus/
│       │   ├── administration/      # invitations, user directory, audit
│       │   ├── attendance/          # check-in/out, breaks, summaries
│       │   ├── auth/                # register, verify, login, refresh, logout
│       │   ├── availability/        # availability calendar, corrections
│       │   ├── meeting/             # meetings, participants, conflicts
│       │   ├── notification/        # feed, preferences, SSE, reminders
│       │   ├── work/                # projects, stages, tasks, reviews
│       │   ├── security/            # JWT filter/service, SecurityConfig
│       │   ├── health/  common/  exceptions/  config/
│       ├── main/resources/
│       │   ├── application.yml
│       │   └── db/migration/        # V1__ … V9__ Flyway scripts
│       └── test/java/com/vishal/nexus/
├── src/                             # React frontend
│   ├── api/client.ts                # single Axios client + ApiError
│   ├── components/                  # layout shell + shadcn/ui
│   ├── features/
│   │   ├── auth/  dashboard/  time/  meetings/
│   │   ├── notifications/  work/  administration/  reports/
│   ├── routes/                      # file-based routes (_workspace = auth shell)
│   ├── lib/  hooks/
│   └── test/                        # Vitest suites
├── public/
├── AGENTS.md                        # architecture decision rules
├── roadmap.md
├── package.json  bun.lock  bunfig.toml  vite.config.ts  tsconfig.json
```

---

## Getting started

### Prerequisites
- **Java 21** and **Maven 3.9+**
- **MySQL 8.x** with a dedicated, empty database and user for NEXUS. Never point it at another application's database.
- An **SMTP server** for verification emails. Locally, any development mail catcher works.
- **Bun** (recommended) or Node.js 20+

### 1. Database

```sql
CREATE DATABASE nexus CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'nexususer'@'localhost' IDENTIFIED BY '<choose-a-password>';
GRANT ALL PRIVILEGES ON nexus.* TO 'nexususer'@'localhost';
FLUSH PRIVILEGES;
```

Flyway creates all tables on first startup.

### 2. Backend

```bash
cp backend/.env.example backend/.env      # then edit values
set -a; source backend/.env; set +a
export NEXUS_JWT_SECRET="$(openssl rand -base64 32)"   # keep stable between restarts
export NEXUS_ORGANIZATION_TIMEZONE=Asia/Kolkata         # any valid Java zone ID
export NEXUS_DAILY_WORK_MINUTES=480

mvn -f backend/pom.xml spring-boot:run
```

The API starts at `http://localhost:8081/api/v1`. Check it with:

```bash
curl http://localhost:8081/api/v1/health
```

Swagger UI is at `http://localhost:8081/api/v1/swagger-ui.html`.

### 3. Frontend

```bash
cp .env.example .env        # VITE_API_BASE_URL=http://localhost:8081/api/v1
bun install
bun run dev
```

Open `http://localhost:8080`. Make sure its origin is listed in `NEXUS_APP_ORIGIN` and `NEXUS_CORS_ALLOWED_ORIGINS`.

### 4. First accounts
- **Employee:** sign up at `/signup`, then open the verification link from the email.
- **Manager:** an administrator issues an invitation under **Administration → Invitations** and shares the one-time link.
- **Administrator:** there is **no public or in-app way** to create the first administrator. It must be provisioned out-of-band by someone with direct database access: register and verify a normal account, then grant it the `ADMIN` role in the `user_roles` table. Do this only on a database you control.

---

## Configuration

### Backend (`NEXUS_*` environment variables)

Secrets and credentials come **only** from environment variables. They have no defaults in `application.yml`.

| Variable | Required | Default | Purpose |
|---|---|---|---|
| `NEXUS_DB_HOST`, `NEXUS_DB_PORT`, `NEXUS_DB_NAME` | yes | – | MySQL location |
| `NEXUS_DB_USERNAME`, `NEXUS_DB_PASSWORD` | yes | – | MySQL credentials |
| `NEXUS_JWT_SECRET` | yes | – | Base64 HMAC key (≥ 256 bits) |
| `NEXUS_APP_ORIGIN` | yes | – | Frontend origin used in email links |
| `NEXUS_CORS_ALLOWED_ORIGINS` | yes | – | Comma-separated trusted origins (also used for the auth Origin check) |
| `NEXUS_SMTP_HOST`, `NEXUS_MAIL_FROM` | yes | – | Outgoing mail |
| `NEXUS_ORGANIZATION_TIMEZONE` | yes | – | Java zone ID for work dates |
| `NEXUS_DAILY_WORK_MINUTES` | yes | – | Daily target, 1–1440 |
| `NEXUS_SERVER_PORT` | no | `8081` | HTTP port |
| `NEXUS_SMTP_PORT` / `_USERNAME` / `_PASSWORD` | no | `587` / empty / empty | SMTP |
| `NEXUS_SMTP_AUTH`, `NEXUS_SMTP_STARTTLS` | no | `true` | SMTP security |
| `NEXUS_COOKIE_SECURE` | no | `true` | Set `false` only for local HTTP |
| `NEXUS_COOKIE_SAME_SITE` | no | `Lax` | `None` requires secure cookies |
| `NEXUS_VERIFICATION_MINUTES` | no | `60` | Email token lifetime |
| `NEXUS_REFRESH_HOURS` / `NEXUS_REMEMBER_DAYS` | no | `12` / `30` | Refresh session lifetimes |
| `NEXUS_JWT_EXPIRATION_MINUTES` | no | `60` | Access token lifetime |
| `NEXUS_AUTH_RATE_LIMIT` | no | `20` | Auth/admin write requests per minute |

> `backend/.env.example` does not yet list `NEXUS_ORGANIZATION_TIMEZONE` and `NEXUS_DAILY_WORK_MINUTES`, but the backend will not start without them.

### Frontend (`.env`)

| Variable | Example | Purpose |
|---|---|---|
| `VITE_API_BASE_URL` | `http://localhost:8081/api/v1` | Backend base URL |
| `VITE_WORKSPACE_ID` | `NX-DEV-01` | Workspace label shown in the shell |

---

## Scripts and commands

| Command | Description |
|---|---|
| `bun run dev` | Start the Vite dev server |
| `bun run build` | Production build |
| `bun run build:dev` | Development-mode build |
| `bun run preview` | Preview the production build |
| `bun run lint` | ESLint |
| `bun run format` | Prettier |
| `bun run test` | Vitest (single run) |
| `bun run test:watch` | Vitest watch mode |
| `mvn -f backend/pom.xml spring-boot:run` | Run the backend |
| `mvn -f backend/pom.xml test` | Backend tests |
| `mvn -f backend/pom.xml clean package` | Build `backend/target/nexus-0.0.1-SNAPSHOT.jar` |

---

## Testing

**Frontend**

```bash
bun run test
```

These cover auth policy, routing, time and calendar utilities, meetings, notifications, the work board, and administration integration and invitation links.

**Backend**

```bash
mvn -f backend/pom.xml test
```

Database integration suites are **skipped unless enabled**. Run them only against a **disposable** database:

```bash
export NEXUS_ATTENDANCE_INTEGRATION=true
export NEXUS_AVAILABILITY_INTEGRATION=true   # also enables meetings, notifications, work suites
export NEXUS_ADMIN_INTEGRATION=true
export NEXUS_AUTH_RATE_LIMIT=200             # test-only value
mvn -f backend/pom.xml test
```

These include concurrency acceptance tests for duplicate submissions and reviews, simultaneous approvals and stage unlock, and invitation revoke-versus-redeem races.

---

## API reference

All paths are relative to `/api/v1`. **E** = any signed-in role, **M** = MANAGER or ADMIN, **A** = ADMIN. Ownership checks on individual records still apply, and records you cannot access return 404.

| Area | Endpoints |
|---|---|
| Health | `GET /health` (public) |
| Auth (public) | `POST /auth/register`, `/auth/verify`, `/auth/resend-verification`, `/auth/login`, `/auth/refresh`, `/auth/logout` |
| Time settings | `GET /time/settings` (E) |
| Attendance | `GET /attendance/me/status`, `GET /attendance/me/history`, `GET /attendance/me/summary`, `POST /attendance/me/check-in`, `/check-out`, `/breaks/start`, `/breaks/end` (E); `GET /attendance/organization` (A) |
| Availability | `GET/POST /availability/me`, `PUT /availability/me/{id}` (E, owner) |
| Corrections | `POST /attendance/corrections`, `GET /attendance/corrections/me` (E); `GET /attendance/corrections/pending`, `POST /attendance/corrections/{id}/review` (A) |
| Meetings | `GET /meetings`, `/meetings/summary`, `/meetings/history`, `/meetings/participants`, `/meetings/{id}`; `POST /meetings`, `/meetings/conflicts`, `/meetings/{id}/cancel`, `/meetings/{id}/response`; `PUT /meetings/{id}` (E, scoped) |
| Notifications | `GET /notifications`, `/notifications/unread-count`, `/notifications/stream` (SSE), `GET/PUT /notifications/preferences`, `POST /notifications/{id}/read`, `/notifications/read-all`, `DELETE /notifications/{id}` (E); `POST /notifications/announcements` (A) |
| Work | `GET /work/projects`, `/work/projects/{id}`, `/work/tasks`, `/work/my-tasks`; `POST /work/tasks/{id}/start`, `/submit` (E, assignee); `POST /work/projects`, `/work/projects/{id}/stages`, `/work/projects/{id}/tasks`, `/work/tasks/{id}/review`, `PUT /work/tasks/{id}/assignees` (M, project owner) |
| Administration | `GET/POST /admin/invitations`, `POST /admin/invitations/{id}/revoke`, `GET /admin/users` (A) |

The OpenAPI JSON is served at `/api/v1/docs`.

---

## Database migrations

| Version | Contents |
|---|---|
| V1 | Baseline `system_metadata` |
| V2 | `users`, `user_roles`, `verification_tokens`, `refresh_tokens`, `manager_invitations` |
| V3 | `attendance_sessions`, `attendance_breaks` |
| V4 | `employee_availability`, `attendance_corrections` |
| V5 | `meetings`, `meeting_participants`, `meeting_history` |
| V6 | `notifications`, `notification_preferences` |
| V7 | `work_projects`, `work_stages`, `work_tasks`, `work_task_assignees`, `work_submissions`, `work_reviews` |
| V8 | WORK notification category and preference |
| V9 | Invitation created/revoked metadata, `administration_audit` |

---

## Security model

- **Authorization is enforced by the backend** through Spring Security plus ownership checks in each service. Role checks in the frontend only decide what to display.
- Passwords are hashed with BCrypt and must be 12–72 characters. Verification tokens, refresh tokens and invitation codes are stored only as SHA-256 hashes.
- The refresh cookie `nexus_refresh` is HttpOnly and scoped to `/api/v1/auth`. Tokens rotate on every refresh, and reusing an old one revokes the whole token family.
- State-changing auth requests must send an `Origin` header that exactly matches a trusted origin. Each IP address gets a per-minute rate limit.
- Administration writes are rate-limited per administrator, and their responses are sent with `Cache-Control: no-store`.
- CORS allows only the configured origins and supports credentials.

---

## Design system

NEXUS uses a dark, industrial, cyber-tech look.

| Token | Value |
|---|---|
| Background | `#090D0F` |
| Surface / panel | `#151B1E` / `#101719` |
| Accent (cyan) / secondary (teal) | `#00D9E8` / `#087F88` |
| Text / muted | `#F5F7F7` / `#89969C` |
| Border | `#293438` |
| Fonts | Space Grotesk (headings), Inter (body), JetBrains Mono (labels) |

---

## Known limitations

- **Reports & Analytics:** `/reports` is a placeholder. No reporting endpoints or exports exist.
- **Organization settings:** `/administration/settings` shows values as unavailable. No settings API exists.
- **Account management:** no editing of user roles or status, and no department or team management. Correction review is admin-only until team membership exists.
- **Password recovery:** the forgot and reset password screens exist, but the backend has **no** matching endpoints yet.
- **Invitations by email:** invitation codes are not emailed automatically. Administrators share the link themselves.
- **Admin bootstrap:** there is no secure built-in procedure for creating the first administrator.
- **Attachments:** work submissions support notes and a link only. Meetings have no file attachments.
- **Dashboards:** all three role dashboards share one navigation page and show no role-specific analytics.
- **Scaling:** rate limiters and the SSE registry live in memory on a single instance. Running more than one instance needs a shared limiter, trusted-proxy configuration and a message broker.
- **Production hardening:** the JDBC URL in `application.yml` disables TLS (`useSSL=false`). Logout does not revoke access tokens that were already issued; they stay valid until they expire. Production SMTP, proxies and load have not been verified.

---

## Roadmap

| Phase | Scope | Status |
|---|---|---|
| 0 | Foundation & Authentication | ✅ Done |
| 1 | Time & Meetings, Notifications | ✅ Done |
| 2 | Work Management | ✅ Done |
| 4 | Administration (invitations, user directory) | ✅ Stages 1–3 done; settings and account management pending |
| 3 | Reports & Analytics | ⏳ Not started |
| 5 | Integration, Security hardening & Testing | ⏳ Not started |

See [`roadmap.md`](roadmap.md) and [`AGENTS.md`](AGENTS.md) for details and architecture rules.
