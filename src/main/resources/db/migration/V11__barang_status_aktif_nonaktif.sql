-- Normalisasi status barang dari kode lama (1/0, aktif/nonaktif) ke string baku.
UPDATE public.barang SET status = 'AKTIF'     WHERE status IN ('1', 'aktif', 'AKTIF');
UPDATE public.barang SET status = 'NON_AKTIF' WHERE status IN ('0', 'nonaktif', 'NON_AKTIF');
