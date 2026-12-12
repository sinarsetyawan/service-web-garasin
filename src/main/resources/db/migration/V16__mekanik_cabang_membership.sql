-- =============================================================================
-- V16: Keanggotaan mekanik pada cabang (membership).
--
-- Sebelumnya `mekanik` hanya terikat ke tenant (`perusahaan_id`) tanpa relasi
-- ke cabang, sehingga seluruh mekanik tenant muncul di semua cabang. Kini
-- penempatan mekanik per-cabang dipindah ke tabel keanggotaan `mekanik_cabang`
-- (meniru pola `pelanggan_perusahaan` / `user_perusahaan`). Mekanik TETAP
-- identitas global per tenant (kolom `mekanik.perusahaan_id` tidak diubah).
-- =============================================================================

-- 1) Tabel keanggotaan mekanik pada cabang.
CREATE TABLE IF NOT EXISTS public.mekanik_cabang (
    id            bigserial   PRIMARY KEY,
    mekanik_id    bigint      NOT NULL,
    cabang_id     bigint      NOT NULL,
    perusahaan_id bigint      NOT NULL,
    status        varchar(2)  DEFAULT '1',
    joined_at     timestamp,
    left_at       timestamp,
    created_at    timestamp,
    updated_at    timestamp,
    created_by    bigint,
    CONSTRAINT uq_mekanik_cabang UNIQUE (mekanik_id, cabang_id),
    CONSTRAINT fk_mc_mekanik    FOREIGN KEY (mekanik_id)    REFERENCES public.mekanik (id),
    CONSTRAINT fk_mc_cabang     FOREIGN KEY (cabang_id)     REFERENCES public.cabang (id),
    CONSTRAINT fk_mc_perusahaan FOREIGN KEY (perusahaan_id) REFERENCES public.perusahaan (id)
);

-- 2) Backfill: tiap mekanik existing -> keanggotaan ke SEMUA cabang tenantnya,
--    agar perilaku lama (mekanik muncul di semua cabang) tetap. Idempotent.
INSERT INTO public.mekanik_cabang
    (mekanik_id, cabang_id, perusahaan_id, status, joined_at, created_at, updated_at, created_by)
SELECT m.id, c.id, m.perusahaan_id,
       '1',
       m.created_at, m.created_at, m.updated_at, m.created_by
FROM public.mekanik m
JOIN public.cabang c ON c.perusahaan_id = m.perusahaan_id
WHERE m.perusahaan_id IS NOT NULL
  AND NOT EXISTS (
        SELECT 1 FROM public.mekanik_cabang mc
        WHERE mc.mekanik_id = m.id AND mc.cabang_id = c.id
  );

-- 3) Index untuk lookup mekanik per cabang.
CREATE INDEX IF NOT EXISTS idx_mc_cabang  ON public.mekanik_cabang (cabang_id);
CREATE INDEX IF NOT EXISTS idx_mc_mekanik ON public.mekanik_cabang (mekanik_id);
