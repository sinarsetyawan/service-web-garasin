-- Prefix search kode booking per tenant (BK...)
CREATE INDEX IF NOT EXISTS idx_booking_service_perusahaan_kode
    ON booking_service(perusahaan_id, kode_booking)
    WHERE kode_booking IS NOT NULL;

-- Search nomor antrian per tenant
CREATE INDEX IF NOT EXISTS idx_antrian_perusahaan_nomor
    ON antrian(perusahaan_id, nomor_antrian);
