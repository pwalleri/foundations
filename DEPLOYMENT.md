# Deployment (Payara + PostgreSQL)

## 1) PostgreSQL
1. Create database (example): `maildock`
2. Create user/password with privileges on that database.

> For a clean start: drop and recreate the database, then redeploy. Flyway will rebuild the schema.

## 2) Payara JDBC resource
Create:
- JDBC Connection Pool: `MailDockPool`
- JDBC Resource (JNDI): `jdbc/MailDockDS`

Connection pool properties (example)
- DataSource Classname: `org.postgresql.ds.PGSimpleDataSource` (or use Driver Classname + URL)
- URL: `jdbc:postgresql://localhost:5432/maildock`
- User/Password: (your credentials)

## 3) Connection validation (important)
If you ever see log spam like **"This connection has been closed"** during deploy (EclipseLink or Flyway), enable pool validation so Payara won’t hand out stale connections:

```bash
asadmin set resources.jdbc-connection-pool.MailDockPool.connection-validation-method=auto-commit
asadmin set resources.jdbc-connection-pool.MailDockPool.is-connection-validation-required=true
asadmin flush-connection-pool MailDockPool
```

## 4) Deploy the WAR
```bash
mvn clean package
```
Deploy `target/maildock.war`.

## 5) Smoke test
```bash
curl http://localhost:8080/maildock/api/health
curl http://localhost:8080/maildock/api/ready
```
