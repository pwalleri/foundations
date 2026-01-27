-- Build 1.1: HTTP audit metadata (all nullable for backward compatibility)
ALTER TABLE foundations_audit.audit_events
    ADD COLUMN IF NOT EXISTS http_method  varchar(16),
    ADD COLUMN IF NOT EXISTS http_path    text,
    ADD COLUMN IF NOT EXISTS http_status  integer,
    ADD COLUMN IF NOT EXISTS remote_ip    text,
    ADD COLUMN IF NOT EXISTS user_agent   text,
    ADD COLUMN IF NOT EXISTS details      jsonb;
