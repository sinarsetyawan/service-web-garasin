-- ─── PEMBELIAN: MODEL HUTANG SUPPLIER & ANGSURAN FLEKSIBEL ──────────────────
-- Metode pembayaran tidak lagi melekat pada pembelian, melainkan pada tiap
-- baris angsuran (pembelian_cicilan). Pembelian cicil = statusPembelian 'cicil'.
-- Pembelian menyimpan total_dibayar & sisa_hutang; tiap angsuran punya
-- metode_pembayaran (TRANSFER/QRIS/TUNAI) dan cicilan_ke (urutan 1,2,3,...).

-- Pindahkan penanda cicil dari metode_pembayaran ke statusPembelian.
UPDATE public.pembelian SET status_pembelian = 'cicil'
    WHERE metode_pembayaran = 'CICIL' AND status_pembelian <> 'lunas';

ALTER TABLE public.pembelian DROP COLUMN metode_pembayaran;

ALTER TABLE public.pembelian
    ADD COLUMN total_dibayar numeric(15,2) NOT NULL DEFAULT 0;

ALTER TABLE public.pembelian
    ADD COLUMN sisa_hutang numeric(15,2) NOT NULL DEFAULT 0;

-- Backfill: pembelian cicil yang belum lunas berhutang penuh sebesar final_total.
UPDATE public.pembelian SET sisa_hutang = final_total
    WHERE status_pembelian = 'cicil';

-- ─── PEMBELIAN CICILAN ──────────────────────────────────────────────────────

ALTER TABLE public.pembelian_cicilan
    ADD COLUMN metode_pembayaran character varying(30);

ALTER TABLE public.pembelian_cicilan
    ADD COLUMN cicilan_ke integer;
