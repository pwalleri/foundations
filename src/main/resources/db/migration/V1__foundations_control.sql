CREATE SCHEMA IF NOT EXISTS foundations_control;

CREATE TABLE foundations_control.users (
    user_id UUID PRIMARY KEY,
    org_id UUID NOT NULL,
    email TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    status TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
