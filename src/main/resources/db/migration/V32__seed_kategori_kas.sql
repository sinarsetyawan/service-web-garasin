-- ─── SEED KATEGORI KAS + AKUN KAS DEFAULT ────────────────────────────────────
-- Seed data awal untuk setiap perusahaan existing:
--   1. Kategori bawaan (is_sistem=true) yang dipakai engine otomatis + kategori
--      manual operasional (gaji, listrik, dll.) — lihat docs §9.2.
--   2. Satu akun "Kas Utama" (tipe KAS, is_default) agar transaksi langsung bisa
--      jalan tanpa setup manual.
-- Idempoten: dilewati bila kode sudah ada per perusahaan (NOT EXISTS guard).

-- ─── KATEGORI KAS SISTEM ─────────────────────────────────────────────────────

INSERT INTO public.kategori_kas (kode, nama, arah, sumber, is_sistem, is_aktif, status, created_at, perusahaan_id, cabang_id)
SELECT k.kode, k.nama, k.arah, k.sumber, k.is_sistem, true, '1', CURRENT_TIMESTAMP, p.id, NULL
FROM public.perusahaan p
CROSS JOIN (
    VALUES
        -- MASUK — OTOMATIS (dipakai engine)
        ('PENJUALAN',        'Penjualan',        'MASUK',  'OTOMATIS', true),
        ('SERVIS',           'Servis',           'MASUK',  'OTOMATIS', true),
        ('RETUR_PEMBELIAN',  'Retur Pembelian',  'MASUK',  'OTOMATIS', true),
        -- MASUK — MANUAL
        ('TAMBAH_MODAL',     'Tambah Modal',     'MASUK',  'MANUAL',   true),
        ('PENDAPATAN_LAIN',  'Pendapatan Lain',  'MASUK',  'MANUAL',   true),
        -- KELUAR — OTOMATIS (dipakai engine)
        ('PEMBELIAN',        'Pembelian',        'KELUAR', 'OTOMATIS', true),
        ('PEMBAYARAN_HUTANG','Pembayaran Hutang','KELUAR', 'OTOMATIS', true),
        ('REFUND',           'Refund',           'KELUAR', 'OTOMATIS', true),
        ('RETUR_PENJUALAN',  'Retur Penjualan',  'KELUAR', 'OTOMATIS', true),
        -- KELUAR — MANUAL (operasional)
        ('GAJI',             'Gaji',             'KELUAR', 'MANUAL',   true),
        ('LISTRIK',          'Listrik',          'KELUAR', 'MANUAL',   true),
        ('AIR',              'Air',              'KELUAR', 'MANUAL',   true),
        ('INTERNET',         'Internet',         'KELUAR', 'MANUAL',   true),
        ('PAJAK',            'Pajak',            'KELUAR', 'MANUAL',   true),
        ('BBM',              'BBM',              'KELUAR', 'MANUAL',   true),
        ('ATK',              'ATK',              'KELUAR', 'MANUAL',   true),
        ('KONSUMSI',         'Konsumsi',         'KELUAR', 'MANUAL',   true),
        ('OPERASIONAL',      'Operasional',      'KELUAR', 'MANUAL',   true),
        ('PEMBELIAN_ASET',   'Pembelian Aset',   'KELUAR', 'MANUAL',   true),
        ('PRIVE',            'Prive',            'KELUAR', 'MANUAL',   true)
) AS k(kode, nama, arah, sumber, is_sistem)
WHERE NOT EXISTS (
    SELECT 1 FROM public.kategori_kas kk
    WHERE kk.perusahaan_id = p.id AND kk.kode = k.kode
);

-- ─── AKUN KAS DEFAULT: "Kas Utama" per perusahaan ────────────────────────────

INSERT INTO public.akun_kas (kode, nama, tipe, saldo_awal, saldo_berjalan, is_default, is_aktif, status, created_at, perusahaan_id, cabang_id)
SELECT 'KAS-UTAMA', 'Kas Utama', 'KAS', 0, 0, true, true, '1', CURRENT_TIMESTAMP, p.id, NULL
FROM public.perusahaan p
WHERE NOT EXISTS (
    SELECT 1 FROM public.akun_kas ak
    WHERE ak.perusahaan_id = p.id AND ak.kode = 'KAS-UTAMA'
);
