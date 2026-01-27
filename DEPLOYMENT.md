# Deployment

## Payara JDBC

- Pool: `FoundationsPool`
- Resource JNDI: `jdbc/MailDockDS`
- URL example: `jdbc:postgresql://localhost:5432/maildock`

## Required config

- `FOUNDATIONS_JWT_SECRET` (env var or system prop), 32+ chars.

## Tenant + correlation headers

- Request:
  - `X-Tenant-Id` (required for most endpoints)
  - `X-Correlation-Id` (optional)
- Response:
  - `X-Correlation-Id` (always)
