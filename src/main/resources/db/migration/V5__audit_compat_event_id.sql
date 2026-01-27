-- Audit compatibility: allow legacy queries that expect event_id
-- We keep audit_id as the true PK, and expose event_id as a generated alias.

ALTER TABLE foundations_audit.audit_events
    ADD COLUMN IF NOT EXISTS event_id UUID
        GENERATED ALWAYS AS (audit_id) STORED;
