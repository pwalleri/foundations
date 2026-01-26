-- V3__dev_seed.sql
-- Dev seed for local login.
-- Safe to re-run.

-- Ensure demo admin user exists
INSERT INTO foundations_control.users (
    user_id,
    org_id,
    email,
    password_hash,
    status
) VALUES (
    '00000000-0000-0000-0000-000000000001',
    '00000000-0000-0000-0000-000000000001',
    'admin@foundations.dev',
    '$argon2id$v=19$m=65536,t=3,p=4$JHk1c0Q1c2pVV2ZrT2lJcw$Q2l1RER0L3ZlWEJkM3J1WmVZV0FvN1E',
    'ACTIVE'
)
ON CONFLICT (user_id) DO NOTHING;

-- Ensure role assignment
INSERT INTO foundations_control.user_roles (user_id, role_id)
VALUES ('00000000-0000-0000-0000-000000000001', 'ORG_ADMIN')
ON CONFLICT (user_id, role_id) DO NOTHING;
