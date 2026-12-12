-- Fase 1: dukungan multi-barcode (banyak barcode -> 1 barang).
-- Barcode pabrik (EAN/UPC) terpisah dari kode_barang (SKU internal auto-generate).

CREATE TABLE barang_barcode (
    id            bigserial PRIMARY KEY,
    barang_id     bigint NOT NULL REFERENCES barang(id) ON DELETE CASCADE,
    barcode       varchar(64) NOT NULL,
    is_primary    boolean NOT NULL DEFAULT false,
    perusahaan_id bigint,
    cabang_id     bigint,
    created_at    timestamp DEFAULT CURRENT_TIMESTAMP
);

-- Pada model per-cabang saat ini, barcode pabrik yang sama sah muncul di beberapa
-- cabang (baris barang berbeda). Keunikan ditegakkan per (cabang, barcode) sehingga
-- di dalam satu cabang sebuah barcode memetakan tepat ke satu barang (untuk scan).
CREATE UNIQUE INDEX uk_barang_barcode ON barang_barcode(cabang_id, barcode);
CREATE INDEX idx_barang_barcode_barang ON barang_barcode(barang_id);

-- ── Optimasi indeks pencarian barang ────────────────────────────────────────
-- List barang selalu difilter perusahaan_id + cabang_id (+ status) dan diurut
-- createdAt desc. Indeks komposit agar tidak seq-scan.
CREATE INDEX idx_barang_perusahaan_cabang_status ON barang(perusahaan_id, cabang_id, status);
CREATE INDEX idx_barang_scope_created ON barang(perusahaan_id, cabang_id, created_at DESC);

-- Search LIKE '%kw%' (leading wildcard) tidak bisa memakai btree biasa.
-- Trigram GIN mempercepat pencarian substring nama/kode/barcode.
CREATE EXTENSION IF NOT EXISTS pg_trgm;
CREATE INDEX idx_barang_nama_trgm ON barang USING gin (LOWER(nama_barang) gin_trgm_ops);
CREATE INDEX idx_barang_kode_trgm ON barang USING gin (LOWER(kode_barang) gin_trgm_ops);
CREATE INDEX idx_barang_barcode_trgm ON barang_barcode USING gin (LOWER(barcode) gin_trgm_ops);
