# Foundations (baseline)

Jakarta EE 10 baseline for 2025 Web Designs products.

- Runtime: Payara Server 7.x
- DB: PostgreSQL 16+
- Auth: JWT (HS256)
- Multi-tenancy: tenant header + Postgres schema routing (`search_path`)
- Audit: forensic audit_events table
- Migrations: Flyway (startup + retries)
- Tests: JUnit (runs in `mvn clean verify`)

## Build

```bash
mvn clean verify
```

## Run (Payara quick notes)

- JDBC JNDI: `jdbc/FoundationsDS`
- Env var / system property:
  - `FOUNDATIONS_JWT_SECRET` (required, 32+ chars)

Health:
```bash
curl http://localhost:8080/maildock/api/health
curl http://localhost:8080/maildock/api/ready
```

Login:
```bash
curl -X POST http://localhost:8080/maildock/api/auth/login ^
  -H "Content-Type: application/json" ^
  -H "X-Tenant-Id: 00000000-0000-0000-0000-000000000001" ^
  -d "{\"email\":\"admin@demo.com\",\"password\":\"admin123\"}"
```
