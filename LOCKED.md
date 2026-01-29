# Locked Behavior (Do Not Regress)

These are intentional platform behaviors that are covered by tests and/or relied on by ops.

## Tenant header rules
- Header name: `X-Tenant-Id`
- For most API routes, the header is **required**.
- Exceptions (tenant not required):
  - `GET /api/health`
  - `GET /api/ready`
  - `POST /api/auth/login`

If a tenant header is missing on a non-exempt route, the API returns `400` with `{ "error": "MISSING_TENANT" }`.

## Thread-safety / cleanup
Tenant context is stored in a `ThreadLocal` and is cleared at the end of each request.

## Acknowledgement policy (v1.4)
- MailDock does **not** require a UI "screen acknowledgement" (no modal/checkbox/button) for custody-changing actions.
- Acknowledgement is satisfied by:
  - an authenticated + authorized API call (JWT + RBAC + tenant scope), and
  - an immutable audit record (`audit_events`) plus a domain event record (`parcel_events`) when the state changes.
- Custody transitions are validated server-side and are idempotent where safe:
  - `RECEIVED -> DELIVERED -> PICKED_UP`
  - repeated calls to deliver/pickup on the same state do **not** emit duplicate events.
