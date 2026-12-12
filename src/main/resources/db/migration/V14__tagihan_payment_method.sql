-- Simpan metode & channel pembayaran yang benar-benar dipakai pada tagihan platform.
-- Nilai diisi dari hasil verifikasi iPaymu (checkTransaction) saat callback pembayaran berhasil.
-- payment_method  : kategori metode, mis. "qris", "va", "cstore", "cc".
-- payment_channel : channel spesifik, mis. "bca", "bni", "mandiri".

ALTER TABLE public.tagihan_platform ADD COLUMN payment_method  character varying(30);
ALTER TABLE public.tagihan_platform ADD COLUMN payment_channel character varying(50);
