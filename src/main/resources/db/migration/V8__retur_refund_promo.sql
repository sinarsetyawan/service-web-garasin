-- =============================================================================
-- V8 — Snapshot promo proporsional pada retur & refund.
-- Saat sebagian item diretur/direfund, porsi promo (sesuai jenis/target promo)
-- ikut dikurangkan dari total pengembalian. Kolom menyimpan snapshot porsinya.
-- =============================================================================

ALTER TABLE public.retur
    ADD COLUMN promo_id bigint,
    ADD COLUMN promo_nama varchar(150),
    ADD COLUMN nominal_promo_retur numeric(10,2) NOT NULL DEFAULT 0;

ALTER TABLE public.transaksi_refund
    ADD COLUMN promo_id bigint,
    ADD COLUMN promo_nama varchar(150),
    ADD COLUMN nominal_promo_refund numeric(15,2) NOT NULL DEFAULT 0;
