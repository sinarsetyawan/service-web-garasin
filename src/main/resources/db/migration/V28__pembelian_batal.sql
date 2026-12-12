-- ─── PEMBELIAN: SOFT-CANCEL (BATAL PEMBELIAN TEMPO) ─────────────────────────
-- Pembelian tempo (cicil) yang ingin dibatalkan tidak dihapus (hard-delete)
-- melainkan ditandai status 'batal' agar riwayat tetap utuh: stok dibalik,
-- seluruh angsuran di-CANCELLED, hutang dinolkan, dengan jejak audit lengkap
-- (kapan / oleh siapa / alasan). Pembelian 'batal' tidak dihitung ke laporan.
-- Status disimpan sebagai String konstanta (draft/lunas/cicil/batal), bukan enum DB.

ALTER TABLE public.pembelian
    ADD COLUMN cancelled_at timestamp without time zone;

ALTER TABLE public.pembelian
    ADD COLUMN cancelled_by bigint;

ALTER TABLE public.pembelian
    ADD COLUMN cancel_reason text;
