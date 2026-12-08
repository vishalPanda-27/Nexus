<!-- LOVABLE:BEGIN -->
> [!IMPORTANT]
> This project is connected to [Lovable](https://lovable.dev). Avoid rewriting
> published git history — force pushing, or rebasing/amending/squashing commits
> that are already pushed — as it rewrites history on Lovable's side and the
> user will likely lose their project history.
>
> Commits you push to the connected branch sync back to Lovable and show up in
> the editor, so keep the branch in a working state.

## What Lovable manages

Rules outside this block are the project's own. Change the pieces below in
Lovable, not by hand. With the [Lovable MCP](https://mcp.lovable.dev)
connected, `send_message` asks Lovable to do it; otherwise ask the user to
use the editor.

- **Database.** Do not add or edit `supabase/migrations/` or `drizzle/`.
  Ask Lovable to change the schema.
- **Generated files.** Do not edit a file whose header says it is automatically
  generated.
- **AI gateway.** Keep model calls on Lovable's gateway, and keep
  `LOVABLE_API_KEY` out of browser code.
- **Connectors.** Lovable provides native connectors. `list_connectors` shows
  which are enabled; `add_connector` only returns the dashboard link. When a
  connector is enabled, calls go through the connector gateway and need
  `LOVABLE_API_KEY`. When Lovable does not provide one, users can bring their
  own key and store it in Secrets.
- **Secrets.** Lovable manages them. Do not put secret values in the repo.
<!-- LOVABLE:END -->

## NEXUS architecture rules

- Backend lives in `backend/` (Spring Boot, package `com.vishal.nexus`), package-by-feature like the CMS (`auth`, `user`, `security/config`, `exceptions`, `audit`, `common`, `config`); keeps modules self-contained.
- All endpoints map under `ApiPaths.API_V1` (`/api/v1`) and return the `ApiResponse` envelope; errors go through `GlobalExceptionHandler`, so the frontend parses one shape.
- Schema changes are new Flyway files in `backend/src/main/resources/db/migration`; Hibernate runs `ddl-auto=validate` only, so the schema is never auto-mutated.
- Roles are the `Role` enum (EMPLOYEE < MANAGER < ADMIN, hierarchy in `SecurityConfig`); authorization is enforced in Spring Security; frontend role checks (`src/types/auth.ts`) are display hints only.
- Frontend calls the backend only through `src/api/client.ts` (Axios + `ApiError`); keeps auth headers and error handling in one place.
- Authenticated pages are children of the pathless `src/routes/_workspace.tsx` layout (AppShell); feature code lives in `src/features/<module>/`, shared shell parts in `src/components/layout/`.
- Secrets/DB credentials come only from `NEXUS_*` environment variables, never defaults in `application.yml`.
- Authentication lives in `src/features/auth`; the workspace guard validates a server-issued session before rendering, and role dashboard guards use exact primary roles to prevent cross-dashboard access.
- Access tokens stay in browser memory; refresh relies on a backend-issued HttpOnly cookie and credentialed requests, so backend cookie/CORS/CSRF contracts must be verified before production use.
- Authentication persistence uses separate user, role, hashed verification, invitation, and refresh-token records in Spring Boot; keeps role assignment authoritative and token rotation transactional.
- Auth POST requests require an explicitly trusted Origin and use a bounded single-instance IP limiter; deploy a shared limiter and trusted-proxy configuration before horizontal scaling.
- JWT authentication reloads verified/enabled account state and current roles on each request; prevents stale JWT claims from retaining disabled or removed privileges.
- Time subspaces nest under the existing guarded Time layout; calendar utilities manipulate display dates only and unavailable business data stays explicit until Spring Boot integration, preventing fabricated attendance state.
- Attendance writes lock the existing owner row and use database uniqueness for daily/active sessions and active breaks; server instants and snapshotted organization policy prevent overlapping or client-forged durations.
- Attendance queries are session-keyed and refreshed via TanStack Query, with mutations never retried automatically; live status polling stays inside the existing client-only workspace guard.
- Availability and correction writes serialize on the attendance owner row; approved corrections retain original timestamps and reviewer decisions, preserve break boundaries, and invalidate attendance queries so derived durations stay authoritative.
- Correction review is admin-only until authoritative team membership exists, and self-review is forbidden; role hierarchy alone must never imply team access.
- Meeting writes lock every involved user row in one sorted native `FOR UPDATE` before any other read, then recheck overlaps; InnoDB snapshots start at the first plain read, so this ordering is what prevents concurrent double-booking.
- Meeting reads are restricted to organizer, participants and admins (others get 404); the participant directory exposes only id, name and email.
- Notifications are written inside the triggering transaction via `NotificationService.notify` and pushed to SSE only after commit; the stream registry is in-memory and single-instance, so clients keep polling as fallback and a shared broker is required before scaling out.
- The notification stream is read with fetch plus the Authorization header, never a token in the URL; reminder idempotency relies on the unique `dedupe_key`.
- Work task writes begin with a native project/task join `FOR UPDATE`, before loading task entities or creating an InnoDB snapshot; `WorkPolicy.cascade` then gates stages under that project lock, preventing duplicate submissions/reviews and missed concurrent unlocks. Completion requires tasks and all approved, with a 1-5 non-self manager rating.
- Work board reads return all tasks only for project owners/admins and assignments only for other members; overview metrics use this same scope to avoid leaking other projects' work.
- Work events use the shared transactional notification service and a separate optional preference; the additive migration preserves existing notification settings and omitted work preferences remain unchanged for older clients.
- Administration APIs use a separate Spring feature with admin-only service/controller guards; invitation revocation and redemption share row locks, issuance returns a random code only once, and invitation mutations record token-free audits in the same transaction.
