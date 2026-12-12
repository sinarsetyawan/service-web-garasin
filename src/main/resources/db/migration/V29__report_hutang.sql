-- ─── LAPORAN: SNAPSHOT HUTANG SUPPLIER ─────────────────────────────────────
-- Menambah posisi utang supplier (sisa hutang belum lunas) ke snapshot laporan
-- harian/bulanan/tahunan, agar informasi hutang tampil di laporan tanpa query
-- berat saat halaman dibuka. Nilai dihitung ulang oleh DailyReportAggregator
-- (SUM sisa_hutang untuk pembelian berstatus 'cicil') setiap kali pembelian /
-- angsuran berubah. Karena saldo berjalan (snapshot), rollup bulanan/tahunan
-- mengambil nilai hari/bulan terakhir — bukan menjumlah antar-periode.
--
-- Kolom (numeric 19,2 / integer, default 0) ditambahkan ke ketiga tabel report.

-- daily_report
ALTER TABLE public.daily_report
    ADD COLUMN total_sisa_hutang numeric(19,2) NOT NULL DEFAULT 0;
ALTER TABLE public.daily_report
    ADD COLUMN total_hutang_jatuh_tempo numeric(19,2) NOT NULL DEFAULT 0;
ALTER TABLE public.daily_report
    ADD COLUMN jumlah_pembelian_hutang integer NOT NULL DEFAULT 0;

-- monthly_report
ALTER TABLE public.monthly_report
    ADD COLUMN total_sisa_hutang numeric(19,2) NOT NULL DEFAULT 0;
ALTER TABLE public.monthly_report
    ADD COLUMN total_hutang_jatuh_tempo numeric(19,2) NOT NULL DEFAULT 0;
ALTER TABLE public.monthly_report
    ADD COLUMN jumlah_pembelian_hutang integer NOT NULL DEFAULT 0;

-- yearly_report
ALTER TABLE public.yearly_report
    ADD COLUMN total_sisa_hutang numeric(19,2) NOT NULL DEFAULT 0;
ALTER TABLE public.yearly_report
    ADD COLUMN total_hutang_jatuh_tempo numeric(19,2) NOT NULL DEFAULT 0;
ALTER TABLE public.yearly_report
    ADD COLUMN jumlah_pembelian_hutang integer NOT NULL DEFAULT 0;
