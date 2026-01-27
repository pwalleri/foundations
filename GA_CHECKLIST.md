# GA Checklist (Foundations baseline)

## Build & tests
- [ ] `mvn clean install` is green on Windows + CI runner
- [ ] No test relies on a running app server
- [ ] JWT secret required and validated (32+ chars)
- [ ] Tenant header enforcement verified (`MISSING_TENANT`)

## Security
- [ ] AuthFilter returns 401 for missing/invalid token
- [ ] SecurityContext is bound (role checks work)
- [ ] Correlation ID is returned on every response
- [ ] Audit log records HTTP + exceptions (verify rows)

## Operations
- [ ] Payara JDBC resource configured: `jdbc/MailDockDS`
- [ ] Flyway migrations run on startup and are idempotent
- [ ] Health/Ready endpoints return 200
- [ ] Basic smoke-test script runs end-to-end

## Release hygiene
- [ ] Version set in `pom.xml`
- [ ] Tag created (e.g., `maildock-baseline-1.0`)
- [ ] Release notes written (CHANGELOG entry)
