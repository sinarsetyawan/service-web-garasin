-- ─── PEMBELIAN CICILAN: SOFT-CANCEL ─────────────────────────────────────────
-- Menambahkan status + audit pembatalan pada angsuran (cicilan) pembelian.
-- Angsuran yang salah input (mis. transfer batal) dapat dibatalkan (CANCELLED)
-- namun tetap tersimpan sebagai riwayat lengkap (kapan / oleh siapa / alasan).
-- Angsuran CANCELLED tidak lagi dihitung ke total_dibayar / sisa_hutang.

ALTER TABLE public.pembelian_cicilan
    ADD COLUMN status character varying(20) NOT NULL DEFAULT 'ACTIVE';

ALTER TABLE public.pembelian_cicilan
    ADD COLUMN cancelled_at timestamp without time zone;

ALTER TABLE public.pembelian_cicilan
    ADD COLUMN cancelled_by bigint;

ALTER TABLE public.pembelian_cicilan
    ADD COLUMN cancel_reason text;
