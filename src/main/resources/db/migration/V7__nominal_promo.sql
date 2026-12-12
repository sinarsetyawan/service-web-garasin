-- =============================================================================
-- V7 — Diskon promo terpisah dari diskon manual.
-- Total potongan = diskon (manual) + nominal_promo (dari promo yang diklaim).
-- =============================================================================

ALTER TABLE public.transaksi
    ADD COLUMN nominal_promo numeric(15,2) NOT NULL DEFAULT 0;

ALTER TABLE public.penjualan
    ADD COLUMN nominal_promo numeric(15,2) NOT NULL DEFAULT 0;
