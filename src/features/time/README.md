# Phase 1 — Time Workspace: Stages 1 and 2

## Stage 2 attendance delivered
Overview, My Time and attendance History now call real Spring Boot attendance endpoints. Backend-owned timestamps/durations, stored sessions/breaks, transactional transitions, pagination, period summaries and organization timezone replace attendance placeholders. Availability and meetings remain Stage 1-only presentation. See `backend/ATTENDANCE_INTEGRATION.md` for exact files, APIs, V3 migration, mandatory attendance environment settings, permissions, tests and integration steps. No auth or shared shell changes.

The Stage 1 description below records the previous delivery; its attendance-only limitations are superseded by Stage 2. The proposed Stage 2 team endpoint remains **not implemented** pending authoritative team membership. Stages 3–5 APIs below remain **not implemented**.

## Delivered scope
UI and navigation only: `/time` (Overview), `/time/my-time`, `/time/meetings`, `/time/history`. The existing workspace session gate protects all four URLs. The main sidebar, header, authentication, roles and unrelated workspaces are unchanged.

Calendar day/week/month navigation, Today, calendar/list switching, daily/weekly/monthly summary selection, history category selection and date filter inputs work as presentation controls. **No attendance, availability, meeting or notification records are fetched or saved in Stage 1.** Dates use the device timezone and say so; organization timezone and working-hour targets are not guessed. Unknown metrics display an em dash, never zero, “Not Started” or fabricated records. Business actions are disabled.

## Responsibilities and dependencies
- Frontend: existing Button, Tabs, Input and Table components; TanStack Router nested Time routes; existing date-fns for calendar dates; lucide-react icons. No new dependencies or configuration changes.
- Backend: none added/changed in Stage 1. Existing Spring Boot authentication/health controllers do not implement the business contracts below.
- Database: no Stage 1 migrations, entities, seeds or data mutations.
- Notifications: unchanged header placeholder. Notification page, persisted events, preferences and SSE/polling are Stage 5, not this stage.

## Proposed APIs required later — NOT IMPLEMENTED
All paths below start with `/api/v1`; use the existing `ApiResponse`/`ApiError` envelope and in-memory JWT authorization through `src/api/client.ts`. Endpoint names and DTOs must be finalized when the relevant stage is approved. No Stage 1 component calls these endpoints.

| Stage | Method/path | Purpose |
|---|---|---|
| 2 | GET `/time/settings` | Authoritative organization timezone and working-hour policy |
| 2 | GET `/attendance/me/status` | Session, break and backend-computed durations |
| 2 | POST `/attendance/me/check-in`, `/check-out`, `/breaks/start`, `/breaks/end` | Atomic ownership-scoped transitions |
| 2 | GET `/attendance/me/history?page=0&size=20&from=…&to=…` | Paginated own history |
| 2 | GET `/attendance/me/summary?period=weekly&date=…` | Daily/weekly/monthly summaries |
| 2 | GET `/attendance/team`, `/attendance/organization` | Team-scoped manager and organization-scoped admin access |
| 3 | GET/POST `/availability/me`; PUT `/availability/me/{id}` | Own availability and permitted future edits |
| 3 | GET `/availability/team` | Authoritative team-scoped view |
| 3 | POST `/attendance/corrections`; GET `/attendance/corrections/pending`; POST `/attendance/corrections/{id}/review` | Correction request and manager approval/rejection |
| 4 | GET/POST `/meetings`; GET/PUT `/meetings/{id}`; POST `/meetings/{id}/cancel` | Participant/organizer-authorized management |
| 4 | POST `/meetings/conflicts` | Check organizer and participant overlap before writes |
| 4 | POST/DELETE `/meetings/{id}/participants[/{userId}]`; PUT `/meetings/{id}/response`; GET `/meetings/{id}/history` | Invitations, responses, participant removal and updates |
| 4 | POST `/meetings/{id}/attachments` | Authorized uploads, validation and storage lifecycle |
| 5 | GET `/notifications`, `/notifications/unread-count`; PATCH `/notifications/{id}/read`, `/notifications/read-all`; DELETE `/notifications/{id}` | Recipient-scoped persistent notification center |
| 5 | GET/PUT `/notifications/preferences`; GET `/notifications/stream` | Preferences and authenticated SSE with polling fallback |
| 5 | POST `/notifications/announcements` | Admin-authorized system messages |

### Illustrative DTO contracts, not live responses
Check-in request: `POST /api/v1/attendance/me/check-in`, body `{}`. Timestamp and user identity are assigned by the backend, not trusted from the browser.

Expected shape after integration (illustration only):
```json
{"success":true,"message":"Checked in","data":{"id":"<attendance-id>","status":"WORKING","checkIn":"<UTC ISO-8601 instant>","checkOut":null,"workedSeconds":0,"breakSeconds":0},"error":null}
```

Availability request:
```json
{"date":"<organization-local YYYY-MM-DD>","startTime":"09:00","endTime":"17:00","status":"AVAILABLE","remarks":""}
```
Expected response: the same validated fields plus backend ID and authoritative owner. These example hours are not organization defaults.

Meeting conflict request:
```json
{"startAt":"<UTC ISO-8601 instant>","endAt":"<UTC ISO-8601 instant>","participantIds":["<user-id>"],"excludeMeetingId":null}
```
Expected response: `data.conflicts` contains overlapping user IDs and slot start/end instants; do not expose other users' private agendas. Recheck conflicts transactionally on create/reschedule, not only during client preview.

Notification list expected response: paginated recipient-owned items containing ID, title, description, category, timestamp, read state and a validated internal resource reference. Unread count is backend-derived, never a local counter.

### Required backend rules and database models
- Stage 2: Attendance, BreakRecord and organization settings; serialize concurrent check-ins and breaks, prevent overlaps and invalid transitions, compute durations server-side, persist consistent instants, return validation errors in the existing envelope. Manager access requires real team membership, not role hierarchy alone.
- Stage 3: EmployeeAvailability and correction requests with authorized reviewer, decision, timestamps and audit history; future editing policy and yesterday corrections use organization-local date boundaries.
- Stage 4: Meeting, MeetingParticipant, attachment metadata and update history; enforce organizer/admin edit permissions, participant ownership and pending/accepted/declined/tentative response states. Scheduled/In Progress/Completed/Cancelled states derive from backend rules.
- Stage 5: Notification, NotificationPreference and reliable reminder deduplication; every read/write/stream/poll scopes to the JWT subject. Preserve critical security/admin notifications regardless of preferences. SSE cannot place access tokens in URLs; use authenticated streaming or an approved secure connection mechanism.
- New MySQL schema must use new Flyway migrations and Hibernate validation; keep the original CMS database untouched. Schema/index/constraint design and SQL verification commands belong to those later stages; there is no Stage 1 SQL to run.
- Validate timezone, positive durations, date ranges, ownership, transitions and concurrency; unauthorized operations return existing 401/403 envelopes, invalid states 4xx, and missing resources 404. Pagination and bounded page sizes must be enforced on the backend.

## Integration
See the individual-file delivery guide for exact file contents and terminal commands. Copy only the delivered paths into your existing frontend root; do not replace the project. No Spring Boot changes or migrations are required. Leave your existing JWT, SMTP, CORS and API configuration intact.

## Stop point
Stage 2 personal attendance is implemented and verified against isolated real MySQL/Spring Boot services. Stop before Stage 3; availability, meetings, notifications and final Phase 1 acceptance require their approved stages. See the Stage 2 integration guide for unverified deployment and team-data gaps.