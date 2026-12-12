-- =============================================================================
-- V2: SuperAdmin membership tidak wajib terikat perusahaan
--
-- Mengubah user_perusahaan.perusahaan_id menjadi nullable agar SuperAdmin
-- (pemilik aplikasi) dapat memiliki membership global tanpa perusahaan.
-- Constraint uq_user_perusahaan pada (user_id, perusahaan_id) perlu diperbarui
-- karena PostgreSQL menganggap NULL != NULL, sehingga dua baris dengan
-- perusahaan_id NULL dan user_id sama tidak melanggar constraint UNIQUE biasa.
-- Biarkan apa adanya — hanya boleh ada satu SuperAdmin global per user.
-- =============================================================================

ALTER TABLE public.user_perusahaan
    ALTER COLUMN perusahaan_id DROP NOT NULL;
