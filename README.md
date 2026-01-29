# MailDock (Payara / Jakarta EE)

MailDock is a multi-tenant parcel/mailroom management service built on **Jakarta EE** and designed for **Payara Server 7** with **PostgreSQL**.

This ZIP contains the backend WAR source for NetBeans/Maven.

## Endpoints
- `GET /maildock/api/health` – liveness
- `GET /maildock/api/ready` – readiness (reflects Flyway startup readiness)

## Local development

### 1) Prereqs
- JDK 17+
- Maven 3.9+
- Payara Server 7.x
- PostgreSQL 16/17

### 2) Payara JDBC resource
Create a JDBC Connection Pool and Resource (names **must match**):
- Pool: `MailDockPool`
- JNDI: `jdbc/MailDockDS`

Driver:
- `org.postgresql.Driver`

URL example:
- `jdbc:postgresql://localhost:5432/maildock`

Credentials:
- your local postgres user/password

### 3) Recommended pool validation (prevents stale/closed connections)
In Payara, enable connection validation and use `auto-commit` (safe for PostgreSQL):

```bash
asadmin set resources.jdbc-connection-pool.MailDockPool.connection-validation-method=auto-commit
asadmin set resources.jdbc-connection-pool.MailDockPool.is-connection-validation-required=true
asadmin flush-connection-pool MailDockPool
```

### 4) Build and deploy

```bash
mvn clean package
```
Deploy the generated `target/maildock.war` to Payara.

## Configuration (env vars)
- `MAILDOCK_FLYWAY_ENABLED` (default: `true`) – run migrations at startup
- `MAILDOCK_FLYWAY_RETRIES` (default: `10`) – retry count
- `MAILDOCK_FLYWAY_RETRY_MS` (default: `1500`) – delay between retries

## Multi-tenancy note
MailDock uses a **schema-per-tenant** approach. The demo tenant UUID used in dev:
- `00000000-0000-0000-0000-000000000001`

A tenant schema name is generated as `t_<uuid without dashes>`.

## Notifications outbox timer (dev/testing)
The background notification worker runs on an EJB timer and does not have an HTTP
request context. In a single-tenant dev environment, set one of the following so
the worker can set `search_path` correctly:

- `MAILDOCK_DEFAULT_TENANT_ID=00000000-0000-0000-0000-000000000001` (recommended)
- `MAILDOCK_TENANT_ID=00000000-0000-0000-0000-000000000001` (fallback)
