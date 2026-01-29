-- Notification outbox (v1.1)
-- Simple, durable queue for notification delivery.

CREATE TABLE IF NOT EXISTS notifications (
    id               UUID PRIMARY KEY,
    parcel_id         UUID NULL,

    channel           TEXT NOT NULL,
    destination       TEXT NULL,

    subject           TEXT NOT NULL,
    body              TEXT NOT NULL,

    status            TEXT NOT NULL,
    attempt_count     INTEGER NOT NULL DEFAULT 0,
    next_attempt_at   TIMESTAMPTZ NOT NULL,
    last_error        TEXT NULL,

    created_at        TIMESTAMPTZ NOT NULL,
    sent_at           TIMESTAMPTZ NULL
);

CREATE INDEX IF NOT EXISTS idx_notifications_status_next
    ON notifications (status, next_attempt_at);

CREATE INDEX IF NOT EXISTS idx_notifications_parcel
    ON notifications (parcel_id);
