-- is_publish pada override cabang
ALTER TABLE layanan_cabang ADD COLUMN IF NOT EXISTS is_publish BOOLEAN NOT NULL DEFAULT FALSE;

-- keluhan + kode booking
ALTER TABLE booking_service ADD COLUMN IF NOT EXISTS keluhan TEXT;
ALTER TABLE booking_service ADD COLUMN IF NOT EXISTS kode_booking VARCHAR(20);

CREATE UNIQUE INDEX IF NOT EXISTS uk_booking_kode_cabang
    ON booking_service(cabang_id, kode_booking)
    WHERE kode_booking IS NOT NULL;

-- line-item layanan terpilih customer
CREATE TABLE IF NOT EXISTS booking_service_layanan (
    id BIGSERIAL PRIMARY KEY,
    booking_service_id BIGINT NOT NULL REFERENCES booking_service(id) ON DELETE CASCADE,
    layanan_id BIGINT NOT NULL REFERENCES layanan(id),
    kode_layanan_snapshot VARCHAR(50),
    nama_layanan_snapshot VARCHAR(255) NOT NULL,
    harga_layanan_snapshot DECIMAL(18,2) NOT NULL DEFAULT 0,
    durasi_snapshot INT,
    perusahaan_id BIGINT NOT NULL,
    cabang_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_bsl_booking ON booking_service_layanan(booking_service_id);
