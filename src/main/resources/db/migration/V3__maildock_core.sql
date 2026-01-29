-- ====================================================================
-- MailDock Core Domain
-- Parcels, Recipients, Storage Locations, Parcel Events
-- ====================================================================

-- -----------------------------
-- Recipients (who receives items)
-- -----------------------------
CREATE TABLE recipients (
    id              UUID PRIMARY KEY,
    email           TEXT NOT NULL,
    full_name       TEXT,
    unit_label      TEXT,
    active          BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX ux_recipients_email ON recipients (email);

-- -----------------------------
-- Storage locations (where parcels live)
-- -----------------------------
CREATE TABLE storage_locations (
    id              UUID PRIMARY KEY,
    code            TEXT NOT NULL,
    description     TEXT,
    active          BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX ux_storage_locations_code ON storage_locations (code);

-- -----------------------------
-- Parcels (current state)
-- -----------------------------
CREATE TABLE parcels (
    id                  UUID PRIMARY KEY,
    carrier             TEXT NOT NULL,
    tracking_number     TEXT,
    recipient_id        UUID REFERENCES recipients(id),
    storage_location_id UUID REFERENCES storage_locations(id),
    status              TEXT NOT NULL,
    received_at         TIMESTAMPTZ,
    delivered_at        TIMESTAMPTZ,
    returned_at         TIMESTAMPTZ,
    notes               TEXT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX ix_parcels_recipient ON parcels (recipient_id);
CREATE INDEX ix_parcels_status ON parcels (status);

-- -----------------------------
-- Parcel events (immutable history)
-- -----------------------------
CREATE TABLE parcel_events (
    id              UUID PRIMARY KEY,
    parcel_id       UUID NOT NULL REFERENCES parcels(id),
    event_type      TEXT NOT NULL,
    -- NOTE: Stored as TEXT to avoid EclipseLink binding JSONB as VARCHAR.
    -- We can upgrade to JSONB later with a provider-specific mapping.
    event_data      TEXT,
    actor_email     TEXT,
    occurred_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX ix_parcel_events_parcel ON parcel_events (parcel_id);
CREATE INDEX ix_parcel_events_type ON parcel_events (event_type);
CREATE INDEX ix_parcel_events_time ON parcel_events (occurred_at);
