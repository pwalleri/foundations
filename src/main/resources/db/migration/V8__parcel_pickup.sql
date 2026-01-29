-- Add pickup timestamp for parcel custody workflow.
ALTER TABLE parcels
    ADD COLUMN IF NOT EXISTS picked_up_at TIMESTAMPTZ;

-- Optional index for common queries.
CREATE INDEX IF NOT EXISTS idx_parcels_picked_up_at ON parcels(picked_up_at);
