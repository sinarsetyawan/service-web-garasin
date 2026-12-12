-- Radius geofence check-in (meter). NULL/0 = validasi lokasi dinonaktifkan untuk cabang ini.
ALTER TABLE public.cabang ADD COLUMN radius_meter INTEGER;
