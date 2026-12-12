-- =============================================================================
-- V9 — Potongan refund mendukung persentase (selaras retur).
-- Potongan bisa diisi nominal (Rp) atau persen (%); persen dihitung dari subtotal.
-- =============================================================================

ALTER TABLE public.transaksi_refund
    ADD COLUMN persen_refund_potongan numeric(5,2) NOT NULL DEFAULT 0;
