-- Align DB schema to the current JPA domain model.
-- This migration is written to be safe on both fresh and existing DBs.

-- Parcels: app expects a text recipient field.
ALTER TABLE parcels
    ADD COLUMN IF NOT EXISTS recipient TEXT;

-- Backfill recipient from recipients table when the old recipient_id model exists.
DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_name='parcels' AND column_name='recipient_id'
    ) THEN
        UPDATE parcels p
           SET recipient = COALESCE(
               p.recipient,
               r.full_name,
               r.email,
               'UNKNOWN'
           )
          FROM recipients r
         WHERE p.recipient_id = r.id
           AND (p.recipient IS NULL OR p.recipient='');
    END IF;
END $$;

UPDATE parcels
   SET recipient = 'UNKNOWN'
 WHERE recipient IS NULL OR recipient='';

ALTER TABLE parcels
    ALTER COLUMN recipient SET NOT NULL;

-- received_at should always exist for ordering/listing.
ALTER TABLE parcels
    ALTER COLUMN received_at SET DEFAULT now();

UPDATE parcels
   SET received_at = now()
 WHERE received_at IS NULL;

ALTER TABLE parcels
    ALTER COLUMN received_at SET NOT NULL;
