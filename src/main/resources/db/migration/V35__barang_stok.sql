-- Fase 2: barang menjadi master per-perusahaan; stok/stok minimum/lokasi rak/harga
-- pindah ke tabel per-cabang barang_stok. Harga bisa di-override per cabang.

CREATE TABLE barang_stok (
    id                  bigserial PRIMARY KEY,
    barang_id           bigint NOT NULL REFERENCES barang(id) ON DELETE CASCADE,
    cabang_id           bigint NOT NULL REFERENCES cabang(id),
    perusahaan_id       bigint NOT NULL,
    stok                integer NOT NULL DEFAULT 0,
    stok_minimum        integer NOT NULL DEFAULT 0,
    lokasi_rak          varchar(255),
    harga_jual_override numeric(15,2),
    harga_beli_override numeric(15,2),
    status              varchar(255) NOT NULL DEFAULT 'AKTIF',
    created_at          timestamp DEFAULT CURRENT_TIMESTAMP,
    updated_at          timestamp DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX uk_barang_stok ON barang_stok(barang_id, cabang_id);
CREATE INDEX idx_barang_stok_scope ON barang_stok(perusahaan_id, cabang_id, status);

-- Backfill mekanis 1:1 dari kolom lama di barang (behavior-preserving)
INSERT INTO barang_stok (barang_id, cabang_id, perusahaan_id, stok, stok_minimum, lokasi_rak, status, created_at, updated_at)
SELECT id, cabang_id, perusahaan_id, COALESCE(stok, 0), COALESCE(stok_minimum, 0), lokasi_rak,
       COALESCE(status, 'AKTIF'), CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM barang
WHERE cabang_id IS NOT NULL;

-- Lepas indeks Fase 1 yang mengacu cabang_id, FK cabang, lalu kolom yang pindah.
DROP INDEX IF EXISTS idx_barang_perusahaan_cabang_status;
DROP INDEX IF EXISTS idx_barang_scope_created;
ALTER TABLE barang DROP CONSTRAINT IF EXISTS fk_barang_cabang;

ALTER TABLE barang
    DROP COLUMN IF EXISTS cabang_id,
    DROP COLUMN IF EXISTS stok,
    DROP COLUMN IF EXISTS stok_minimum,
    DROP COLUMN IF EXISTS lokasi_rak;

-- Indeks master baru (perusahaan-scoped) menggantikan yang mengacu cabang.
CREATE INDEX idx_barang_perusahaan_status ON barang(perusahaan_id, status);
CREATE INDEX idx_barang_perusahaan_created ON barang(perusahaan_id, created_at DESC);
