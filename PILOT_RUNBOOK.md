# Pilot Runbook (Foundations baseline)

This runbook is for first real-world deployments of Foundations as the shared base for product modules.

## Prereqs
- Payara Server 7.x
- PostgreSQL 16+
- JDBC resource `jdbc/MailDockDS`
- `FOUNDATIONS_JWT_SECRET` set

## Steps
1. Deploy `maildock.war`
2. Confirm startup logs show:
   - Flyway validated/applied migrations
   - Application deployed successfully
3. Run smoke tests:
   - `/api/health`
   - `/api/ready`
   - `/api/meta/version`
4. Confirm tenant enforcement:
   - no tenant header -> `MISSING_TENANT`
   - tenant header -> auth filter runs
5. Confirm login works with dev seed:
   - `admin@demo.com` / `admin123`
6. Confirm audit rows appear in `audit_events`

## Rollback
- Undeploy the WAR
- No data migrations are destructive in baseline; rollback is typically just undeploy
- If needed, drop the tenant schema(s) created during pilot

## Escalation signals
- Repeated 500s from exception mapper
- Flyway migration failures (schema state drift)
- Missing correlation IDs
- Audit events not being written
