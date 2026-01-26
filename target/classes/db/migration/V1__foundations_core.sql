-- V1__foundations_core.sql
CREATE SCHEMA IF NOT EXISTS foundations_control;

CREATE TABLE foundations_control.users (
    id UUID PRIMARY KEY,
    email TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
