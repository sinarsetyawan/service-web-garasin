-- Master barang: konfigurasi reminder servis per komponen
ALTER TABLE public.barang ADD COLUMN is_reminder boolean DEFAULT false;
ALTER TABLE public.barang ADD COLUMN interval_km integer;
ALTER TABLE public.barang ADD COLUMN interval_bulan integer;

-- Transaksi barang: data reminder per pemasangan
ALTER TABLE public.transaksi_barang ADD COLUMN kendaraan_id bigint;
ALTER TABLE public.transaksi_barang ADD COLUMN pelanggan_id bigint;
ALTER TABLE public.transaksi_barang ADD COLUMN km_service integer;
ALTER TABLE public.transaksi_barang ADD COLUMN km_reminder integer;
ALTER TABLE public.transaksi_barang ADD COLUMN tanggal_service date;
ALTER TABLE public.transaksi_barang ADD COLUMN tanggal_reminder date;
ALTER TABLE public.transaksi_barang ADD COLUMN status_reminder character varying(20);

ALTER TABLE ONLY public.transaksi_barang
    ADD CONSTRAINT fk_transaksi_barang_kendaraan FOREIGN KEY (kendaraan_id) REFERENCES public.kendaraan(id);
ALTER TABLE ONLY public.transaksi_barang
    ADD CONSTRAINT fk_transaksi_barang_pelanggan FOREIGN KEY (pelanggan_id) REFERENCES public.pelanggan(id);
