-- Backfill created_at untuk baris lama yang hanya punya updated_at.
UPDATE public.master_data
SET created_at = COALESCE(updated_at, NOW())
WHERE created_at IS NULL;

-- Pastikan updated_at juga terisi bila masih null.
UPDATE public.master_data
SET updated_at = COALESCE(created_at, NOW())
WHERE updated_at IS NULL;
