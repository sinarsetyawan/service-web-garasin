-- Status master daftar kendaraan: '1' = aktif, '0' = nonaktif (selaras supplier).
ALTER TABLE public.daftar_kendaraan
    ADD COLUMN status character varying(2) NOT NULL DEFAULT '1';
