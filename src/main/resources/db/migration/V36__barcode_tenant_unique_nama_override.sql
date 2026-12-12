-- Fase 3: barcode menjadi identitas per-tenant (1 barcode -> 1 kode_barang) +
-- override nama master per cabang.

-- Override nama per cabang
ALTER TABLE barang_stok ADD COLUMN nama_override varchar(255);

-- Dedup barcode duplikat lintas cabang: pertahankan baris ber-id terkecil
-- per (perusahaan_id, barcode), buang sisanya, agar unique per-tenant bisa dipasang.
DELETE FROM barang_barcode a USING barang_barcode b
 WHERE a.perusahaan_id = b.perusahaan_id
   AND a.barcode = b.barcode
   AND a.id > b.id;

-- Keunikan barcode kini per perusahaan (bukan per cabang)
DROP INDEX IF EXISTS uk_barang_barcode;
CREATE UNIQUE INDEX uk_barang_barcode_perusahaan ON barang_barcode(perusahaan_id, barcode);
