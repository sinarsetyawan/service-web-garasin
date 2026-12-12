-- =============================================================================
-- V22: Mekanik menjadi profil (extension) dari akun User ber-role Mekanik.
--
-- Identitas mekanik (nama/email/no_hp/alamat) kini diambil dari tabel `users`,
-- status/role dari `user_perusahaan`. Tabel `mekanik` hanya menyimpan atribut
-- profesi: kode_mekanik, spesialisasi, pengalaman + tautan user_id.
-- Penempatan multi-cabang tetap lewat `mekanik_cabang` (V16) — TIDAK di-drop.
--
-- MIGRASI BERSIH (dev): row `mekanik` lama ber-user_id NULL akan melanggar
-- NOT NULL di bawah. Reset DB dev / kosongkan transaksi_layanan + mekanik
-- sebelum apply.
-- =============================================================================

ALTER TABLE public.mekanik DROP COLUMN IF EXISTS nama;
ALTER TABLE public.mekanik DROP COLUMN IF EXISTS no_hp;
ALTER TABLE public.mekanik DROP COLUMN IF EXISTS email;
ALTER TABLE public.mekanik DROP COLUMN IF EXISTS alamat;
ALTER TABLE public.mekanik DROP COLUMN IF EXISTS status;

ALTER TABLE public.mekanik ALTER COLUMN user_id SET NOT NULL;
