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
