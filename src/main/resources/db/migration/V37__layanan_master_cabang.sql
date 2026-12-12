-- Master layanan + override per cabang (mirror ringan barang_stok).

ALTER TABLE layanan ADD COLUMN IF NOT EXISTS kode_layanan varchar(50);

CREATE UNIQUE INDEX IF NOT EXISTS uk_layanan_kode ON layanan(kode_layanan) WHERE kode_layanan IS NOT NULL;

CREATE TABLE layanan_cabang (
    id                      bigserial PRIMARY KEY,
    layanan_id              bigint NOT NULL REFERENCES layanan(id) ON DELETE CASCADE,
    cabang_id               bigint NOT NULL REFERENCES cabang(id),
    perusahaan_id           bigint NOT NULL,
    nama_override           varchar(100),
    harga_layanan_override  numeric(15,2),
    durasi_override         integer,
    status                  varchar(255) NOT NULL DEFAULT 'AKTIF',
    created_at              timestamp DEFAULT CURRENT_TIMESTAMP,
    updated_at              timestamp DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX uk_layanan_cabang ON layanan_cabang(layanan_id, cabang_id);
CREATE INDEX idx_layanan_cabang_scope ON layanan_cabang(perusahaan_id, cabang_id, status);

-- Backfill kode unik untuk data existing (format migrasi; layanan baru pakai NomorTransaksiService SV/...).
UPDATE layanan
SET kode_layanan = 'SV/MIG/' || perusahaan_id || '/' || LPAD(id::text, 6, '0')
WHERE kode_layanan IS NULL;

ALTER TABLE layanan ALTER COLUMN kode_layanan SET NOT NULL;

-- Backfill layanan_cabang: satu baris per (layanan, cabang) dalam perusahaan yang sama.
INSERT INTO layanan_cabang (layanan_id, cabang_id, perusahaan_id, status, created_at, updated_at)
SELECT l.id, c.id, l.perusahaan_id,
       CASE WHEN l.status_layanan = '1' THEN 'AKTIF' ELSE 'NON_AKTIF' END,
       CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM layanan l
JOIN cabang c ON c.perusahaan_id = l.perusahaan_id
WHERE NOT EXISTS (
    SELECT 1 FROM layanan_cabang lc
    WHERE lc.layanan_id = l.id AND lc.cabang_id = c.id
);
