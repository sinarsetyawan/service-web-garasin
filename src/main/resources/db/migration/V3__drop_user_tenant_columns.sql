-- =============================================================================
-- V3: Lepas kolom tenant-bound (perusahaan/cabang/role/status) dari `users`.
--
-- Identitas user (email/password/google) kini terpisah dari keanggotaan tenant
-- yang dikelola di tabel `user_perusahaan` (lihat entity UserPerusahaan).
-- Kolom warisan di `users` tidak lagi dipetakan entity maupun dipakai kode.
-- Backfill data lama dulu agar tidak ada membership yang hilang, baru drop.
-- Semua DROP memakai IF EXISTS agar aman bila kolom/constraint sudah dilepas
-- manual di sebagian environment.
-- =============================================================================

-- 1) Backfill: setiap user dengan perusahaan_id -> satu membership (idempotent).
INSERT INTO public.user_perusahaan
    (user_id, perusahaan_id, cabang_id, role_id, status, joined_at, created_at, updated_at)
SELECT u.id, u.perusahaan_id, u.cabang_id, u.role_id,
       COALESCE(u.status, '1'),
       u.created_at, u.created_at, u.updated_at
FROM public.users u
WHERE u.perusahaan_id IS NOT NULL
  AND NOT EXISTS (
        SELECT 1 FROM public.user_perusahaan up
        WHERE up.user_id = u.id AND up.perusahaan_id = u.perusahaan_id
  );

-- 2) Lepas FK constraint dari users.
ALTER TABLE public.users DROP CONSTRAINT IF EXISTS fk_users_perusahaan;
ALTER TABLE public.users DROP CONSTRAINT IF EXISTS fk_users_cabang;
ALTER TABLE public.users DROP CONSTRAINT IF EXISTS fk_role;

-- 3) Lepas kolom warisan.
ALTER TABLE public.users DROP COLUMN IF EXISTS perusahaan_id;
ALTER TABLE public.users DROP COLUMN IF EXISTS cabang_id;
ALTER TABLE public.users DROP COLUMN IF EXISTS role_id;
ALTER TABLE public.users DROP COLUMN IF EXISTS status;
