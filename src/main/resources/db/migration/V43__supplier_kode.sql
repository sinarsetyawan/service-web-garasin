-- Kode supplier: <2 digit nomor urut cabang><3 digit sequence per cabang>, contoh 01001.
-- Supplier tetap milik perusahaan (dipakai lintas cabang); cabang_id hanya menandai
-- cabang tempat supplier didaftarkan, bukan pembatasan akses.

ALTER TABLE supplier ADD COLUMN kode_supplier VARCHAR(20);
ALTER TABLE supplier ADD COLUMN cabang_id BIGINT REFERENCES cabang(id);
ALTER TABLE supplier ADD COLUMN nomor_urut INTEGER;

-- Backfill supplier lama. Mereka tidak punya jejak cabang, jadi ditetapkan ke cabang
-- dengan nomor_urut terkecil (cabang pusat) dan diberi sequence berdasarkan urutan id
-- supaya hasilnya deterministik.
WITH pusat AS (
    SELECT DISTINCT ON (perusahaan_id)
           perusahaan_id,
           id AS cabang_id,
           nomor_urut
    FROM cabang
    ORDER BY perusahaan_id, nomor_urut
),
seq AS (
    SELECT s.id,
           p.cabang_id,
           COALESCE(p.nomor_urut, 0) AS nomor_cabang,
           ROW_NUMBER() OVER (PARTITION BY s.perusahaan_id ORDER BY s.id) AS urut
    FROM supplier s
    LEFT JOIN pusat p ON p.perusahaan_id = s.perusahaan_id
)
UPDATE supplier s
SET cabang_id     = seq.cabang_id,
    nomor_urut    = seq.urut,
    kode_supplier = LPAD(seq.nomor_cabang::text, 2, '0') || LPAD(seq.urut::text, 3, '0')
FROM seq
WHERE seq.id = s.id;

-- Kolom sengaja dibiarkan nullable supaya migrasi tidak gagal pada data anomali
-- (mis. supplier tanpa perusahaan); keunikan tetap dijaga index parsial di bawah.
CREATE UNIQUE INDEX ux_supplier_kode_per_perusahaan
    ON supplier (perusahaan_id, kode_supplier)
    WHERE kode_supplier IS NOT NULL;
