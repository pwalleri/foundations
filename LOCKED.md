# Foundations Lock

This repo is **locked** to prevent accidental breakage from renames and duplicate endpoints.

## Locked public contract

### Context root
- `foundations` (WAR name)

### REST base path
- **/api** (set in `com.foundations.JakartaRestConfiguration`)

### Required endpoints
- `GET /api/health`
- `GET /api/ready`

## Locked names (do not rename)

- JNDI DataSource: `jdbc/FoundationsPool`
- Flyway schema: `foundations_control`

## Rules (non-negotiable)

1. **No renaming packages, files, endpoints, JNDI names, or schemas** unless we bump a version and provide a migration note.
2. **One route = one handler**. Never create a second class/method that maps to the same HTTP method + path.
3. All changes must include tests. Two guard tests already exist:
   - `ApiLockedPathsTest`
   - `NoDuplicateJaxRsRoutesTest`
