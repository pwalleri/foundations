-- V2__foundations_control.sql
-- Bring schema in line with runtime code (AuthResource + AuditService).
-- Idempotent so a partially-created DB won't brick startup.

-- Control schema base objects
CREATE SCHEMA IF NOT EXISTS foundations_control;

CREATE TABLE IF NOT EXISTS foundations_control.organizations (
    org_id UUID PRIMARY KEY,
    name TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Demo org (stable UUID)
INSERT INTO foundations_control.organizations (org_id, name)
VALUES ('00000000-0000-0000-0000-000000000001', 'Foundations (Dev)')
ON CONFLICT (org_id) DO NOTHING;

-- Users table: V1 created (id,email,password_hash,created_at).
-- Runtime expects: user_id, org_id, email, password_hash, status, created_at.
DO $$
BEGIN
  IF EXISTS (
      SELECT 1 FROM information_schema.columns
      WHERE table_schema='foundations_control' AND table_name='users' AND column_name='id'
  ) AND NOT EXISTS (
      SELECT 1 FROM information_schema.columns
      WHERE table_schema='foundations_control' AND table_name='users' AND column_name='user_id'
  ) THEN
      ALTER TABLE foundations_control.users RENAME COLUMN id TO user_id;
  END IF;
END $$;

ALTER TABLE foundations_control.users
    ADD COLUMN IF NOT EXISTS org_id UUID;

-- Backfill org_id for existing rows (first run)
UPDATE foundations_control.users
SET org_id = '00000000-0000-0000-0000-000000000001'
WHERE org_id IS NULL;

ALTER TABLE foundations_control.users
    ALTER COLUMN org_id SET NOT NULL;

ALTER TABLE foundations_control.users
    ADD COLUMN IF NOT EXISTS status TEXT NOT NULL DEFAULT 'ACTIVE';

-- Index
CREATE INDEX IF NOT EXISTS idx_users_email
    ON foundations_control.users (email);

-- FK (guarded)
DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_users_org') THEN
    ALTER TABLE foundations_control.users
      ADD CONSTRAINT fk_users_org
      FOREIGN KEY (org_id) REFERENCES foundations_control.organizations(org_id);
  END IF;
END $$;

-- RBAC
CREATE TABLE IF NOT EXISTS foundations_control.roles (
    role_id TEXT PRIMARY KEY,
    description TEXT
);

INSERT INTO foundations_control.roles (role_id, description) VALUES
 ('ORG_ADMIN', 'Organization administrator'),
 ('AUDITOR', 'Audit reader')
ON CONFLICT (role_id) DO NOTHING;

CREATE TABLE IF NOT EXISTS foundations_control.user_roles (
    user_id UUID NOT NULL,
    role_id TEXT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES foundations_control.users(user_id) ON DELETE CASCADE,
    CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES foundations_control.roles(role_id) ON DELETE CASCADE
);

-- Audit schema
CREATE SCHEMA IF NOT EXISTS foundations_audit;

CREATE TABLE IF NOT EXISTS foundations_audit.audit_events (
    audit_id UUID PRIMARY KEY,
    occurred_at TIMESTAMPTZ NOT NULL,
    org_id UUID,
    tenant_id UUID,
    user_id UUID,
    action TEXT NOT NULL,
    resource TEXT NOT NULL,
    correlation_id TEXT
);

CREATE INDEX IF NOT EXISTS idx_audit_events_occurred_at
    ON foundations_audit.audit_events (occurred_at DESC);

CREATE INDEX IF NOT EXISTS idx_audit_events_org
    ON foundations_audit.audit_events (org_id);
