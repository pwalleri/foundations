-- ====================================================================
-- MailDock Indexes
-- Performance + Analytics Readiness
-- ====================================================================

-- -----------------------------
-- Parcels
-- -----------------------------
CREATE INDEX ix_parcels_tracking
    ON parcels (tracking_number);

CREATE INDEX ix_parcels_received_at
    ON parcels (received_at);

CREATE INDEX ix_parcels_delivered_at
    ON parcels (delivered_at);

-- -----------------------------
-- Parcel Events
-- -----------------------------
CREATE INDEX ix_parcel_events_actor
    ON parcel_events (actor_email);

CREATE INDEX ix_parcel_events_type_time
    ON parcel_events (event_type, occurred_at DESC);

-- JSONB search (future AI / analytics / audit queries)
CREATE INDEX ix_parcel_events_data
    ON parcel_events
    USING GIN (to_tsvector('simple', coalesce(event_data,'')));
-- -----------------------------
-- Recipients
-- -----------------------------
CREATE INDEX ix_recipients_active
    ON recipients (active);

-- -----------------------------
-- Storage Locations
-- -----------------------------
CREATE INDEX ix_storage_locations_active
    ON storage_locations (active);
