-- =============================================================================
-- V5: Jadikan `pelanggan` identitas GLOBAL lintas perusahaan.
--
-- Sebelumnya `pelanggan` terikat ke satu perusahaan via kolom `perusahaan_id`,
-- sehingga orang yang sama harus didaftarkan ulang di tiap perusahaan (duplikat).
-- Kini relasi pelanggan<->perusahaan dipindah ke tabel keanggotaan
-- `pelanggan_perusahaan` (meniru pola `user_perusahaan`). Kendaraan & transaksi
-- TETAP per-perusahaan (FK perusahaan_id masing-masing tidak diubah).
--
-- Catatan: baris pelanggan duplikat yang SUDAH ADA dibiarkan apa adanya (tiap
-- baris jadi identitas + keanggotaan sendiri). Perilaku baru mencegah duplikat
-- baru lewat lookup global di layer aplikasi.
-- =============================================================================

-- 1) Tabel keanggotaan pelanggan pada perusahaan.
CREATE TABLE IF NOT EXISTS public.pelanggan_perusahaan (
    id            bigserial   PRIMARY KEY,
    pelanggan_id  integer     NOT NULL,
    perusahaan_id bigint      NOT NULL,
    status        varchar(2)  DEFAULT '1',
    joined_at     timestamp,
    left_at       timestamp,
    created_at    timestamp,
    updated_at    timestamp,
    created_by    bigint,
    CONSTRAINT uq_pelanggan_perusahaan UNIQUE (pelanggan_id, perusahaan_id),
    CONSTRAINT fk_pp_pelanggan  FOREIGN KEY (pelanggan_id)  REFERENCES public.pelanggan (id),
    CONSTRAINT fk_pp_perusahaan FOREIGN KEY (perusahaan_id) REFERENCES public.perusahaan (id)
);

-- 2) Backfill: tiap pelanggan existing -> satu keanggotaan ke perusahaannya (idempotent).
INSERT INTO public.pelanggan_perusahaan
    (pelanggan_id, perusahaan_id, status, joined_at, created_at, updated_at, created_by)
SELECT p.id, p.perusahaan_id,
       COALESCE(p.status, '1'),
       p.created_at, p.created_at, p.updated_at, p.created_by
FROM public.pelanggan p
WHERE p.perusahaan_id IS NOT NULL
  AND NOT EXISTS (
        SELECT 1 FROM public.pelanggan_perusahaan pp
        WHERE pp.pelanggan_id = p.id AND pp.perusahaan_id = p.perusahaan_id
  );

-- 3) Lepas FK & kolom perusahaan_id dari pelanggan (identitas kini global).
ALTER TABLE public.pelanggan DROP CONSTRAINT IF EXISTS fk_pelanggan_perusahaan;
ALTER TABLE public.pelanggan DROP COLUMN IF EXISTS perusahaan_id;

-- 4) Index untuk lookup identitas global by email / no_hp.
CREATE INDEX IF NOT EXISTS idx_pelanggan_email ON public.pelanggan (LOWER(email));
CREATE INDEX IF NOT EXISTS idx_pelanggan_no_hp ON public.pelanggan (no_hp);
CREATE INDEX IF NOT EXISTS idx_pp_perusahaan ON public.pelanggan_perusahaan (perusahaan_id);
