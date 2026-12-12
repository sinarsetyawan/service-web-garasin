-- Tambah kolom koordinat lokasi cabang (OpenStreetMap pin)
ALTER TABLE public.cabang ADD COLUMN latitude  NUMERIC(10,8);
ALTER TABLE public.cabang ADD COLUMN longitude NUMERIC(11,8);
