# NEXUS Phase 1 Stage 3 — Availability and corrections

## Delivered and checkpoint
Availability submission, saved day/week/month calendar, future editing, yesterday's completed attendance corrections, personal request history, and admin approval/rejection. Authentication and shared shell remain unchanged. Meetings are **not implemented in the backend yet**: Stage 4 starts after approval of this Stage 3 report. Notifications/reminders are Stage 5.

## Verification
- 76 backend tests passed, zero failures/errors/skips with both real attendance and availability MySQL integration flags enabled; isolated MySQL 8.4.11, Java 21, Spring Boot 3.5.15.
- 39 frontend tests passed; targeted lint has no errors or warnings; latest preview signal `build OK`.
- **Authenticated availability path: VERIFIED.** Actual browser login with an isolated verified test account → save tomorrow's entry → edit → reload/session refresh → saved entry read back from MySQL. Desktop calendar and mobile form screenshots checked; no page errors.
- **Authenticated correction action: VERIFIED via HTTP**, using JWTs issued by the real JwtService for isolated enabled/verified accounts. Pending request leaves attendance untouched; admin approval changes the saved timestamp and recalculated history to nine hours; two concurrent decisions return exactly 200/409. Self-review returns 403. Rejection preserves original attendance and stores its decision.
- **Alternative-owner protection: VERIFIED.** HTTP payload includes another user's `userId`; availability and correction stored owners equal the JWT subject. Another user cannot edit/read the first user's personal records. Invalid bearer tokens return 401.
- **Guest path: VERIFIED rejection, not guest persistence.** No token returns 401; these features intentionally have no guest rows.
- Browser API requests were relayed to an isolated real Spring Boot server because this preview has no permanent Spring Boot proxy. No fake responses or session bypass were used. Test account provisioning was isolated and is not a production signup test; SMTP was unavailable, so registration mail was not reverified this stage.

## Files
New backend: `availability/AvailabilityEntry.java`, `AttendanceCorrection.java`, `AvailabilityRepository.java`, `CorrectionRepository.java`, `AvailabilityDtos.java`, `AvailabilityMapper.java`, `AvailabilityPolicy.java`, `AvailabilityService.java`, `AvailabilityController.java` under `backend/src/main/java/com/vishal/nexus/`.
New schema: `backend/src/main/resources/db/migration/V4__availability_corrections.sql`.
Tests: `backend/src/test/java/com/vishal/nexus/availability/AvailabilityPolicyTest.java`, `AvailabilityIntegrationTest.java`; `src/test/availability-policy.test.ts`.
New frontend: `src/features/time/availability/contracts.ts`, `api.ts`, `AvailabilitySection.tsx`.
Changed existing: `src/features/time/pages/MyTimePage.tsx` replaces disabled availability controls; `src/features/time/components/TimeCalendar.tsx` accepts saved entries, organization dates and range changes while preserving old meeting placeholder use. `src/features/time/README.md`, `AGENTS.md`, `roadmap.md` document stage scope and safety rules. No auth, shared shell, prior migrations, configuration, dependencies or attendance transition files changed.

## Backend and frontend responsibilities
Spring services assign owners, timestamps and organization dates; validate inputs; serialize writes; apply approved corrections; enforce transaction boundaries. Spring Security checks employee access (inherited by managers/admins) and admin review. The frontend uses the existing Axios client, memory-only session token, session-keyed TanStack Query, no automatic mutation retries, error/empty/loading states and confirmation forms. UI checks do not grant permissions.

Availability status values: AVAILABLE, UNAVAILABLE, REMOTE, LEAVE. End must follow start within the same date; touching intervals do not overlap. New entries may be today/future. Edits require both original and new dates to be future. Remarks ≤1000 characters. Calendar range ≤366 days. Correction reason and decision note required, ≤1000 characters; list page ≥0 and size 1–100.

## Schema
V4 adds `employee_availability` and `attendance_corrections` only. Owner foreign keys refer to NEXUS users. Date indexes support personal calendars; correction indexes support owner history/pending review. A generated unique pending-session key prevents duplicate pending corrections. Original/proposed timestamps, reason, immutable final status, reviewer, note and decision instant form the correction audit record. Past and pending corrections are not overwritten. No seed data and no original CMS database writes. Flyway owns schema; Hibernate stays `validate`.

## API contract
Every path begins `/api/v1`, requires `Authorization: Bearer <existing access token>` and returns the existing ApiResponse envelope. No owner/organizer ID is accepted as authority.

| Method | Path | Permission / purpose |
|---|---|---|
| GET | `/availability/me?from=YYYY-MM-DD&to=YYYY-MM-DD` | Own calendar |
| POST | `/availability/me` | Own today/future entry |
| PUT | `/availability/me/{id}` | Own future entry |
| POST | `/attendance/corrections` | Request correction for own yesterday's completed session |
| GET | `/attendance/corrections/me?page=0&size=20` | Own correction history |
| GET | `/attendance/corrections/pending?page=0&size=20` | Admin pending review |
| POST | `/attendance/corrections/{id}/review` | Admin other than request owner |

Availability request example (illustrative hours, not organization policy):
```json
{"date":"2026-11-16","startTime":"09:00","endTime":"17:00","status":"AVAILABLE","remarks":"Working remotely"}
```
Entry data example:
```json
{"id":"<entry-id>","date":"2026-11-16","startTime":"09:00:00","endTime":"17:00:00","status":"AVAILABLE","remarks":"Working remotely","timezone":"Asia/Kolkata","updatedAt":"2026-11-15T18:00:00Z"}
```
Calendar data is `{today, timezone, entries}`. POST/PUT returns the entry inside `{success:true,message,data,error:null,timestamp}`.

Correction request (ISO instants with explicit UTC/offset, in the attendance record's snapshotted timezone/date):
```json
{"checkIn":"2026-11-14T08:00:00+05:30","checkOut":"2026-11-14T17:00:00+05:30","reason":"Actual arrival was earlier"}
```
Decision request:
```json
{"status":"APPROVED","note":"Times checked against the attendance record"}
```
Use `REJECTED` for rejection. Correction data: `{id,userId,sessionId,checkIn,checkOut,originalIn,originalOut,reason,status,createdAt,reviewedAt,reviewerId,decisionNote}`. Lists return `{content,page,size,totalElements,totalPages}`.

Errors: 400 invalid date/time/range or missing required fields; 401 absent/invalid/disabled session; 403 non-admin review or self-review; 404 unavailable/other-owner entry or missing yesterday session; 409 overlapping availability, incomplete attendance, duplicate pending request, reviewed request, changed original attendance, invalid existing break boundaries or overlapping attendance. Approval preserves all existing breaks and rejects bounds that exclude them. Correction times must remain within yesterday's snapshotted date; overnight-session correction is not supported.

## Manual Linux integration
Use the supplied individual source files, not a replacement repository. The Lovable frontend lives at project root; if your local checkout uses `frontend/`, apply `src/...` files under that frontend root. Apply `backend/...` files under your existing backend root.
1. Stop Spring Boot; keep MySQL running. Back up your NEXUS database with your usual secured credentials (never the CMS database).
2. Create the directories:
```bash
mkdir -p backend/src/main/java/com/vishal/nexus/availability
mkdir -p backend/src/test/java/com/vishal/nexus/availability
mkdir -p src/features/time/availability
```
3. Copy each complete new file from this delivery to its exact path. Replace only the listed changed existing files. Do not copy dependencies, generated routeTree, test credentials or any isolated database files.
4. Keep your existing NEXUS environment and SMTP/JWT/CORS settings. Stage 2's `NEXUS_ORGANIZATION_TIMEZONE` and `NEXUS_DAILY_WORK_MINUTES` remain required. No new environment variables or packages are needed.
5. Start backend; Flyway automatically applies V4 (do not execute V4 manually or edit V1–V3):
```bash
cd backend
mvn test
mvn spring-boot:run
```
6. In another terminal, start the existing frontend using its normal configured API address, e.g. `VITE_API_BASE_URL=http://localhost:8081/api/v1` and trusted frontend Origin:
```bash
npm install
npm run test
npm run dev
```
7. Sign in → Time → My Time. Save tomorrow's availability, click its calendar entry, edit, reload and check it persists. For corrections, use an account with yesterday's completed attendance and a different admin account; do not manufacture attendance in production.
8. For real integration tests **only against a disposable test database**, set your normal NEXUS variables to that database, then:
```bash
export NEXUS_AVAILABILITY_INTEGRATION=true
export NEXUS_ATTENDANCE_INTEGRATION=true
cd backend
mvn test
```
Integration tests insert isolated test accounts/attendance and require MySQL; flags are test-only and must not be enabled against production. Without flags, the two real integration classes are skipped, while the other tests run.

## Database checks
Run with your normal secure mysql client configuration against NEXUS:
```sql
SELECT version,description,success FROM flyway_schema_history ORDER BY installed_rank;
SHOW CREATE TABLE employee_availability;
SHOW CREATE TABLE attendance_corrections;
SELECT id,user_id,work_date,start_time,end_time,status,zone_id FROM employee_availability ORDER BY updated_at DESC LIMIT 20;
SELECT id,user_id,session_id,status,original_in,proposed_in,reviewer_id,reviewed_at FROM attendance_corrections ORDER BY created_at DESC LIMIT 20;
SELECT user_id,session_id,COUNT(*) FROM attendance_corrections WHERE status='PENDING' GROUP BY user_id,session_id HAVING COUNT(*)>1;
```
The last query must return no rows. Check stored owner IDs against the account that actually sent the request, not a payload field.

## Remaining gaps and explicit stop
- Manager team calendar/review needs authoritative team membership. Managers currently use personal features only; admins review organization pending corrections. No invented team hierarchy or organization-wide manager access.
- Correction dialog submission and admin dialog were not exercised end-to-end in a browser; actual HTTP correction actions and MySQL persistence/concurrency were verified. Existing-break containment has implementation checks but additional real MySQL break-specific correction regression coverage remains for Stage 6.
- Correction input currently uses explicit ISO timestamps with offsets, not an organization-local date/time picker. Overnight correction, changing break records, deleting availability and availability revision audit are outside this delivery.
- Calendar loads its visible range without page pagination (bounded to 366 days); correction lists are paginated. Production data volume/load remains unverified.
- Published Spring Boot connectivity/CORS/cookie deployment and SMTP are not verified this stage; the preview must reach your real service for normal use. No login bypass added.
- Meetings backend/UI integration, attachments, reminders and notifications are not delivered. Pause here for Stage 4 approval as agreed.
