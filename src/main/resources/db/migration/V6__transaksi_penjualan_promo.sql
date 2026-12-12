-- =============================================================================
-- V6 — Snapshot promo yang diklaim pada transaksi & penjualan.
-- Menyimpan referensi (promo_id) + snapshot (kode/nama) agar info promo tetap
-- tampil saat record dibuka kembali, walau promo kelak dihapus (FK ON DELETE SET NULL).
-- =============================================================================

ALTER TABLE public.transaksi
    ADD COLUMN promo_id   bigint,
    ADD COLUMN promo_kode character varying(50),
    ADD COLUMN promo_nama character varying(150);

ALTER TABLE public.penjualan
    ADD COLUMN promo_id   bigint,
    ADD COLUMN promo_kode character varying(50),
    ADD COLUMN promo_nama character varying(150);

ALTER TABLE ONLY public.transaksi
    ADD CONSTRAINT fk_transaksi_promo FOREIGN KEY (promo_id) REFERENCES public.promo(id) ON DELETE SET NULL;
ALTER TABLE ONLY public.penjualan
    ADD CONSTRAINT fk_penjualan_promo FOREIGN KEY (promo_id) REFERENCES public.promo(id) ON DELETE SET NULL;
