CREATE SCHEMA IF NOT EXISTS foundations_control;
CREATE SCHEMA IF NOT EXISTS foundations_audit;
CREATE SCHEMA IF NOT EXISTS foundations_registry;

CREATE TABLE IF NOT EXISTS foundations_control.organizations (
    org_id UUID PRIMARY KEY,
    name TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS foundations_control.tenants (
    tenant_id UUID PRIMARY KEY,
    org_id UUID NOT NULL REFERENCES foundations_control.organizations(org_id),
    tenant_key TEXT NOT NULL UNIQUE,
    db_name TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS foundations_control.users (
    user_id UUID PRIMARY KEY,
    org_id UUID NOT NULL REFERENCES foundations_control.organizations(org_id),
    email TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS foundations_control.roles (
    role_id TEXT PRIMARY KEY,
    description TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS foundations_control.user_roles (
    user_id UUID NOT NULL REFERENCES foundations_control.users(user_id),
    role_id TEXT NOT NULL REFERENCES foundations_control.roles(role_id),
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE IF NOT EXISTS foundations_audit.audit_events (
    audit_id UUID PRIMARY KEY,
    occurred_at TIMESTAMPTZ NOT NULL,
    org_id UUID,
    tenant_id UUID,
    user_id UUID,
    action TEXT NOT NULL,
    resource TEXT NOT NULL,
    correlation_id UUID NOT NULL,
    details JSONB
);

CREATE INDEX IF NOT EXISTS idx_audit_time ON foundations_audit.audit_events (occurred_at);
CREATE INDEX IF NOT EXISTS idx_audit_corr ON foundations_audit.audit_events (correlation_id);
