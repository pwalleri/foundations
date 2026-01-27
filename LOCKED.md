# Foundations Lock

This repo is **locked** to prevent accidental breakage from renames and duplicate endpoints.

## Locked public contract

### Context root
- `maildock` (WAR name)

### REST base path
- **/api** (set in `com.maildock.api.ApiApplication`)

### Required endpoints
- `GET /api/health`
- `GET /api/ready`
- `POST /api/auth/login`
- `GET /api/auth/me`

### Auth contract
- `POST /api/auth/login` is **public** (no Authorization header required)
- All other `/api/auth/*` endpoints are **protected** and require `Authorization: Bearer <JWT>`
- `AuthFilter` must bind a `SecurityContext` so `@RolesAllowed` works

## Locked names (do not rename)

- JNDI DataSource: `jdbc/MailDockDS`
- Flyway schema: `maildock_control`

## Rules (non-negotiable)

1. **No renaming packages, files, endpoints, JNDI names, or schemas** unless we bump a version and provide a migration note.
2. **One route = one handler**. Never create a second class/method that maps to the same HTTP method + path.
3. All changes must include tests.
