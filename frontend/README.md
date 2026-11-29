# bo-copilot frontend (Angular)

A simple Angular 22 web app for the bank back-office copilot. No UI library: plain CSS in `src/styles.css`.
It talks only to the **api-gateway** on `http://localhost:8080` (set in `src/environments/environment.ts`).
The gateway allows `http://localhost:4200` in its CORS config (`api-gateway/.../config/CorsConfig.java`).

## Run it

Needs Node.js 22.12+ (check with `node -v`). On the Mac: `brew install node` if missing.

```bash
cd frontend
npm install          # first time only
npm start            # = ng serve, opens on http://localhost:4200
```

Start the backend first (`docker compose up` in the repo root, or from the IDE) and restart the api-gateway once
after pulling this change, so it picks up the new CORS origin. Check it with `curl localhost:8080/actuator/health`.

Build for production: `npm run build` (output in `dist/frontend/browser`).

## Roles and screens

The project PDF has 2 roles: **Branch Employee** and **Supervisor**. The backend splits them into 3
(`common-lib/.../Role.java`): `MAKER` = employee, `CHECKER` = employee who also approves (inherits MAKER),
`SUPERVISOR` = admin/oversight (inherits nothing). The frontend follows the backend.

| Screen | Route | MAKER | CHECKER | SUPERVISOR | Backend endpoint | PDF requirement |
|---|---|:-:|:-:|:-:|---|---|
| Login | `/login` | ✓ | ✓ | ✓ | `POST /api/auth/login` | Login and authenticated access |
| Dashboard | `/dashboard` | ✓ | ✓ | ✓ | `GET /api/requests` | (summary) |
| Ask Copilot (ask + assist) | `/copilot` | ✓ | ✓ | ✓ (no draft) | `POST /api/copilot/ask`, `/assist` | Ask questions, citations, refusal |
| My Copilot History | `/copilot/history` | ✓ | ✓ | ✓ | `GET /api/copilot/runs/me` | Run ID tracing |
| Knowledge Base (list) | `/documents` | | | ✓ | `GET /api/documents` (SUPERVISOR) | Document metadata |
| Upload document | `/documents` (form) | | | ✓ | `POST /api/documents` (SUPERVISOR) | Ingestion PDF + Markdown |
| My Requests | `/requests` | ✓ | ✓ | | `GET /api/requests` | Status and history of own requests |
| New request | `/requests/new` | ✓ | ✓ | | `POST /api/requests` | Create requests (a MAKER cannot edit them) |
| Request details + history | `/requests/:id` | ✓ | ✓ | | `GET /api/requests/{id}`, `GET /api/audit-log?requestId=` | Outcome, change history |
| Approval Queue | `/approvals` | | ✓ | | `GET /api/requests?status=PENDING_APPROVAL` | Pending approval queue |
| Approve / Reject / Edit and approve | `/requests/:id` buttons, `/requests/:id/edit?approve=1` | | ✓ (assignee only) | | `PUT /api/requests/{id}` (CHECKER) with new status | Approve, reject, edit and approve |
| Audit Log | `/audit` | | ✓ | ✓ | `GET /api/audit-log` | Approval and execution history |
| Users | `/users` | | | ✓ | `GET/POST/PATCH /api/users` (SUPERVISOR) | Roles and permissions |
| AI Usage & Cost | `/copilot/runs` | | | ✓ | `GET /api/copilot/runs` (SUPERVISOR) | Token usage and cost per request |

The same role lists are in `src/app/core/menu.ts` (sidebar) and `src/app/app.routes.ts` (guards).
**Hiding a screen is not security.** The backend must refuse the call too (see "Backend gaps" below).

## Files

```
frontend/
└── src/
    ├── environments/environment.ts   apiUrl = http://localhost:8080
    ├── styles.css               all styles
    └── app/
        ├── app.config.ts        HttpClient + interceptor + router
        ├── app.routes.ts        every screen and its allowed roles
        ├── core/
        │   ├── models.ts        TypeScript types = backend DTOs
        │   ├── auth.service.ts  login, logout, reads the role from the JWT
        │   ├── auth.interceptor.ts  adds "Authorization: Bearer ..." and logs out on 401
        │   ├── auth.guard.ts    authGuard (logged in?) and roleGuard (right role?)
        │   ├── menu.ts          sidebar items per role
        │   └── api.service.ts   every backend call in one place
        ├── layout/shell.ts      sidebar + top bar
        └── pages/               one file per screen (template inside the .ts)
```

How login works: `POST /api/auth/login` returns `accessToken`. We save it in `localStorage`, decode the middle
part of the JWT to read `sub` (username) and `role`, and the interceptor sends it on every call.

## Backend gaps found while building this (fix before the demo)

1. **Anyone can approve.** `PUT /api/requests/{id}` has no role or owner check and takes `status` from the body,
   so a MAKER can send `"status": "APPROVED"` from Postman. That breaks PDF acceptance step 4.
   Fix: add `POST /api/approvals/{id}/approve` and `/reject` in request-service with
   `@PreAuthorize("hasRole('CHECKER')")` + "assignee is me" + "status is PENDING_APPROVAL" checks
   (the gateway already routes `/api/approvals/**`), and stop `PUT` from changing the status.
2. **Anyone can read any request.** `GET /api/requests/{id}` doesn't check that I created it or I'm the assignee.
3. ~~`/api/users` is not routed by the gateway~~ Fixed: the auth-service route is now `Path=/api/auth/**,/api/users/**`.
4. **Self-registration picks any role.** `POST /api/auth/register` is public and accepts `role: SUPERVISOR`.
   Force `MAKER` there, or remove it and let the supervisor create users.
5. **No rejection reason.** The PDF needs "reject with a recorded reason". Add a `rejectionReason` column and send it
   with the reject call.
6. **Audit log is open to everyone** and to any `userId`. Restrict `GET /api/audit-log` to CHECKER/SUPERVISOR,
   or to the caller's own requests.

When these are fixed, update `api.service.ts` (`updateRequest` for edits only, plus new `approve` / `reject` methods).
