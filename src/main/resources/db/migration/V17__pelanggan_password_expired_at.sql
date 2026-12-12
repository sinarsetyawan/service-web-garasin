-- Kolom masa berlaku password sementara pelanggan (diisi 1 hari saat create).
ALTER TABLE public.pelanggan
  ADD COLUMN IF NOT EXISTS password_expired_at timestamp without time zone;
