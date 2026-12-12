# Skenario Pengujian Manual — TagihanSchedulerService

Dokumen ini berisi skenario uji manual + script SQL untuk memverifikasi dua proses
cron pada `TagihanSchedulerService` secara end-to-end di DB PostgreSQL nyata
(`bengkel` @ `localhost:5432`).

Method yang diuji:

| Method | Cron default | Tugas |
|--------|--------------|-------|
| `generateInvoice()` | `0 5 1 * * ?` | Loop semua perusahaan → buat `tagihan_platform` sesuai `billing_day`, agregasi `Transaksi`+`Penjualan` 1 bulan ke belakang, terapkan *floor* fee minimum. |
| `checkOverdueInvoices()` | `0 0 1 * * ?` | Tandai tagihan `pending` lewat tempo → `overdue`; mulai cascade status platform; geser `status_platform` non-ACTIVE sesuai boundary tanggal. |

Konstanta cascade (`PlatformLifecycleService`): GRACE = +7 hari, LIMITED = +1 bulan,
SUSPENDED = +3 bulan, TERMINATED = +6 bulan — **kumulatif** dihitung dari `jatuh_tempo`.
`defaultFeePlatform` diambil dari `master_data.key = 'fee_platform_bill'`, fallback `20000.00`.

> ⚠️ Semua data uji memakai prefix `nama_perusahaan = 'UJI SCHEDULER ...'` agar mudah
> dibersihkan (lihat [Bagian D](#bagian-d--verifikasi-end-to-end--cleanup)).

---

## Bagian A — Cara Men-trigger Scheduler Secara Manual

Belum ada endpoint trigger, jadi pakai **override cron** (tanpa ubah kode produksi).

1. Edit `src/main/resources/application-local.properties`, set cron ke ~2 menit dari
   sekarang. Contoh jika sekarang jam **14:30**:

   ```properties
   # overdue dulu, baru generate (urutan sama seperti produksi)
   scheduler.tagihan.overdue.cron=0 32 14 * * ?
   scheduler.tagihan.generate.cron=0 33 14 * * ?
   ```

   Format cron: `detik menit jam hari bulan hari-minggu`.

2. Siapkan data uji (SQL di bawah) **sebelum** jam menyala.
3. Restart aplikasi, tunggu jam menyala, amati log `com.bengkel.mitra_bengkel` (level INFO).
4. Marker log sukses:
   - `"Daily invoice generation selesai: X dibuat, Y dilewati."`
   - `"Platform lifecycle update completed. ... N tagihan overdue baru, M perusahaan berpindah status."`

> Alternatif (di luar scope dokumen ini): menambah endpoint dev-only
> `POST /api/admin/scheduler/run-generate` & `run-overdue` bila ingin trigger berulang
> tanpa restart. Tidak dibahas karena di sini fokus skenario manual + SQL.

**Prinsip data:**

- `generateInvoice` hanya jalan bila `today.getDayOfMonth() == billing_day` (atau pada
  hari `trial_ended_at` berakhir). Karena itu setiap skenario *generate* memakai
  `billing_day = EXTRACT(DAY FROM CURRENT_DATE)`.
- Periode tagihan = **bulan lalu** (`today.minusMonths(1)`), periode transaksi yang
  diagregasi = `[today - 1 bulan, today)` (eksklusif hari ini).
- Tabel `transaksi` punya FK NOT NULL ke `pelanggan` & `kendaraan`; skenario sengaja
  dirancang minim insert. Hanya skenario agregasi (G3) menyisipkan transaksi, dengan
  *reuse* `pelanggan_id`/`kendaraan_id`/`cabang_id` milik tenant yang sudah ada.

---

## Bagian B — Skenario `generateInvoice()`

| ID | Nama | Hasil diharapkan |
|----|------|------------------|
| G1 | Happy path tanpa transaksi (floor fee) | 1 baris `tagihan_platform` `status='pending'`, `total_transaksi=0`, `total_fee_platform=20000.00`, `invoice_number=0001`+yymmdd+`0001`, `jatuh_tempo`=hari ini+7, periode = bulan/tahun **lalu** |
| G2 | Tagihan pertama akhir trial | GENERATED; `billing_day` ter-set = `min(day(trial_ended_at),28)`; invoice dibuat walau hari ≠ billing_day |
| G3 | Agregasi transaksi + minimum fee | `total_transaksi` = jumlah baris lunas dalam periode; `total_fee_platform` = SUM(fee_platform); baris `tagihan_platform_detail` per cabang |
| G4 | Bukan hari billing → skip | Tidak ada invoice baru |
| G5 | Guard duplikat → skip | Tidak ada invoice kedua |
| G6 | TERMINATED → skip | Tidak ada invoice |

### Setup

```sql
-- =========================================================
-- G1: Happy path tanpa transaksi → fee = floor 20.000
-- =========================================================
INSERT INTO perusahaan (nama_perusahaan, status_platform, kode_langganan, billing_day, onboarding_completed, created_at)
VALUES ('UJI SCHEDULER G1', 'ACTIVE', '0001', EXTRACT(DAY FROM CURRENT_DATE), true, now());

-- =========================================================
-- G2: Tagihan pertama saat trial berakhir hari ini
--     billing_day NULL → diisi oleh scheduler dari trial_ended_at
--
--     PENTING: trial_ended_at harus MASIH di masa depan hari ini
--     (akhir hari, 23:59:59) supaya checkOverdueInvoices() yang jalan
--     LEBIH DULU tetap mengevaluasi status = TRIAL (now < trial_ended_at).
--     Boundary cascade diisi persis seperti applyTrialSchedule() di produksi
--     (grace = trialEnded+7h, limited +1bln, suspended +3bln, terminated +6bln,
--     kumulatif). Tanpa ini, evaluateStatus() jatuh ke TERMINATED dan invoice
--     pertama tidak akan dibuat.
-- =========================================================
INSERT INTO perusahaan (nama_perusahaan, status_platform, kode_langganan, billing_day,
                       trial_started_at, trial_ended_at,
                       platform_grace_until, platform_limited_until,
                       platform_suspended_until, terminated_at,
                       onboarding_completed, created_at)
VALUES ('UJI SCHEDULER G2', 'TRIAL', '0002', NULL,
        now() - INTERVAL '14 day',
        date_trunc('day', now()) + INTERVAL '1 day' - INTERVAL '1 second',  -- trial_ended_at = hari ini 23:59:59
        date_trunc('day', now()) + INTERVAL '7 day',                         -- grace   = trialEnded + 7 hari
        date_trunc('day', now()) + INTERVAL '7 day' + INTERVAL '1 month',    -- limited = grace + 1 bulan
        date_trunc('day', now()) + INTERVAL '7 day' + INTERVAL '4 month',    -- suspended = limited + 3 bulan
        date_trunc('day', now()) + INTERVAL '7 day' + INTERVAL '10 month',   -- terminated = suspended + 6 bulan
        true, now());

-- =========================================================
-- G3: Agregasi transaksi lunas + minimum fee
-- =========================================================
INSERT INTO perusahaan (nama_perusahaan, status_platform, kode_langganan, billing_day, onboarding_completed, created_at)
VALUES ('UJI SCHEDULER G3', 'ACTIVE', '0003', EXTRACT(DAY FROM CURRENT_DATE), true, now());

-- Cabang untuk tenant G3 (dibutuhkan transaksi & detail tagihan)
INSERT INTO cabang (perusahaan_id, kode_cabang, nama_cabang, status, created_at)
SELECT id, 'CB-G3', 'Cabang G3', '1', now()
FROM perusahaan WHERE nama_perusahaan = 'UJI SCHEDULER G3';

-- CATATAN SKEMA:
--  • `pelanggan` GLOBAL (tidak punya perusahaan_id). Relasi pelanggan→tenant
--    lewat tabel join `pelanggan_perusahaan`. `pelanggan.id` bertipe integer.
--  • `kendaraan.merk` NOT NULL; `kendaraan` punya perusahaan_id sendiri.
--  • `transaksi.subtotal_layanan` & `subtotal_barang` NOT NULL.

-- Pelanggan global
INSERT INTO pelanggan (nama, no_hp, status, created_at, updated_at)
VALUES ('Pelanggan G3', '081200000003', '1', now(), now());

-- Keanggotaan pelanggan pada tenant G3 (tabel join)
INSERT INTO pelanggan_perusahaan (pelanggan_id, perusahaan_id, status, joined_at, created_at, updated_at)
SELECT pl.id, p.id, '1', now(), now(), now()
FROM pelanggan pl, perusahaan p
WHERE pl.nama = 'Pelanggan G3' AND p.nama_perusahaan = 'UJI SCHEDULER G3';

-- Kendaraan milik pelanggan (merk NOT NULL; perusahaan_id diisi)
INSERT INTO kendaraan (pelanggan_id, perusahaan_id, nomor_polisi, merk, status, created_at)
SELECT pl.id, p.id, 'B 1234 UJI', 'Honda', '1', now()
FROM pelanggan pl, perusahaan p
WHERE pl.nama = 'Pelanggan G3' AND p.nama_perusahaan = 'UJI SCHEDULER G3';

-- 2 transaksi LUNAS dalam periode (5 & 3 hari lalu) → IKUT terhitung
INSERT INTO transaksi (kode_transaksi, pelanggan_id, kendaraan_id, perusahaan_id, cabang_id,
                       tanggal_servis, subtotal_layanan, subtotal_barang, total_biaya,
                       final_total_biaya, fee_platform, status_servis, status_pembayaran, created_at)
SELECT 'TRX-G3-1', pl.id, kn.id, p.id, cb.id,
       now() - INTERVAL '5 day', 150000, 0, 150000, 150000, 15000,
       'selesai', 'lunas', now() - INTERVAL '5 day'
FROM perusahaan p
JOIN pelanggan pl ON pl.nama = 'Pelanggan G3'
JOIN kendaraan kn ON kn.nomor_polisi = 'B 1234 UJI'
JOIN cabang    cb ON cb.perusahaan_id = p.id AND cb.kode_cabang = 'CB-G3'
WHERE p.nama_perusahaan = 'UJI SCHEDULER G3';

INSERT INTO transaksi (kode_transaksi, pelanggan_id, kendaraan_id, perusahaan_id, cabang_id,
                       tanggal_servis, subtotal_layanan, subtotal_barang, total_biaya,
                       final_total_biaya, fee_platform, status_servis, status_pembayaran, created_at)
SELECT 'TRX-G3-2', pl.id, kn.id, p.id, cb.id,
       now() - INTERVAL '3 day', 200000, 0, 200000, 200000, 20000,
       'selesai', 'lunas', now() - INTERVAL '3 day'
FROM perusahaan p
JOIN pelanggan pl ON pl.nama = 'Pelanggan G3'
JOIN kendaraan kn ON kn.nomor_polisi = 'B 1234 UJI'
JOIN cabang    cb ON cb.perusahaan_id = p.id AND cb.kode_cabang = 'CB-G3'
WHERE p.nama_perusahaan = 'UJI SCHEDULER G3';

-- Baris NEGATIF (harus DIABAIKAN): belum_lunas, draft, dan di luar periode (40 hari lalu)
INSERT INTO transaksi (kode_transaksi, pelanggan_id, kendaraan_id, perusahaan_id, cabang_id,
                       tanggal_servis, subtotal_layanan, subtotal_barang, total_biaya,
                       final_total_biaya, fee_platform, status_servis, status_pembayaran, created_at)
SELECT 'TRX-G3-NEG-BELUM', pl.id, kn.id, p.id, cb.id,
       now() - INTERVAL '2 day', 100000, 0, 100000, 100000, 99999,
       'selesai', 'belum_lunas', now() - INTERVAL '2 day'
FROM perusahaan p
JOIN pelanggan pl ON pl.nama = 'Pelanggan G3'
JOIN kendaraan kn ON kn.nomor_polisi = 'B 1234 UJI'
JOIN cabang    cb ON cb.perusahaan_id = p.id AND cb.kode_cabang = 'CB-G3'
WHERE p.nama_perusahaan = 'UJI SCHEDULER G3';

INSERT INTO transaksi (kode_transaksi, pelanggan_id, kendaraan_id, perusahaan_id, cabang_id,
                       tanggal_servis, subtotal_layanan, subtotal_barang, total_biaya,
                       final_total_biaya, fee_platform, status_servis, status_pembayaran, created_at)
SELECT 'TRX-G3-NEG-DRAFT', pl.id, kn.id, p.id, cb.id,
       now() - INTERVAL '4 day', 100000, 0, 100000, 100000, 88888,
       'draft', 'lunas', now() - INTERVAL '4 day'
FROM perusahaan p
JOIN pelanggan pl ON pl.nama = 'Pelanggan G3'
JOIN kendaraan kn ON kn.nomor_polisi = 'B 1234 UJI'
JOIN cabang    cb ON cb.perusahaan_id = p.id AND cb.kode_cabang = 'CB-G3'
WHERE p.nama_perusahaan = 'UJI SCHEDULER G3';

INSERT INTO transaksi (kode_transaksi, pelanggan_id, kendaraan_id, perusahaan_id, cabang_id,
                       tanggal_servis, subtotal_layanan, subtotal_barang, total_biaya,
                       final_total_biaya, fee_platform, status_servis, status_pembayaran, created_at)
SELECT 'TRX-G3-NEG-LAMA', pl.id, kn.id, p.id, cb.id,
       now() - INTERVAL '40 day', 100000, 0, 100000, 100000, 77777,
       'selesai', 'lunas', now() - INTERVAL '40 day'
FROM perusahaan p
JOIN pelanggan pl ON pl.nama = 'Pelanggan G3'
JOIN kendaraan kn ON kn.nomor_polisi = 'B 1234 UJI'
JOIN cabang    cb ON cb.perusahaan_id = p.id AND cb.kode_cabang = 'CB-G3'
WHERE p.nama_perusahaan = 'UJI SCHEDULER G3';
-- Ekspektasi G3: total_transaksi = 2, total_fee_platform = 35000 (15000 + 20000)

-- =========================================================
-- G4: Bukan hari billing → skip
--     billing_day = besok (atau kemarin bila hari ini tanggal 1)
-- =========================================================
INSERT INTO perusahaan (nama_perusahaan, status_platform, kode_langganan, billing_day, onboarding_completed, created_at)
VALUES ('UJI SCHEDULER G4', 'ACTIVE', '0004',
        CASE WHEN EXTRACT(DAY FROM CURRENT_DATE) = 28
             THEN 1 ELSE EXTRACT(DAY FROM CURRENT_DATE) + 1 END,
        true, now());

-- =========================================================
-- G5: Guard duplikat → skip (sudah ada tagihan periode bulan lalu)
-- =========================================================
INSERT INTO perusahaan (nama_perusahaan, status_platform, kode_langganan, billing_day, onboarding_completed, created_at)
VALUES ('UJI SCHEDULER G5', 'ACTIVE', '0005', EXTRACT(DAY FROM CURRENT_DATE), true, now());

INSERT INTO tagihan_platform (perusahaan_id, periode_bulan, periode_tahun, total_transaksi,
                             total_fee_platform, status, invoice_number, jatuh_tempo, created_at)
SELECT id,
       EXTRACT(MONTH FROM (CURRENT_DATE - INTERVAL '1 month')),
       EXTRACT(YEAR  FROM (CURRENT_DATE - INTERVAL '1 month')),
       0, 20000.00, 'pending', '0005DUMMY0001', CURRENT_DATE + 7, now()
FROM perusahaan WHERE nama_perusahaan = 'UJI SCHEDULER G5';

-- =========================================================
-- G6: TERMINATED → skip
-- =========================================================
INSERT INTO perusahaan (nama_perusahaan, status_platform, kode_langganan, billing_day, onboarding_completed, created_at)
VALUES ('UJI SCHEDULER G6', 'TERMINATED', '0006', EXTRACT(DAY FROM CURRENT_DATE), true, now());
```

### Verifikasi `generateInvoice()`

```sql
SELECT p.nama_perusahaan, tp.invoice_number, tp.periode_bulan, tp.periode_tahun,
       tp.total_transaksi, tp.total_fee_platform, tp.status, tp.jatuh_tempo
FROM perusahaan p
LEFT JOIN tagihan_platform tp ON tp.perusahaan_id = p.id
WHERE p.nama_perusahaan LIKE 'UJI SCHEDULER G%'
ORDER BY p.nama_perusahaan;
```

Hasil yang diharapkan:

| Tenant | Invoice dibuat? | Catatan |
|--------|-----------------|---------|
| G1 | ✅ | `total_fee_platform=20000.00`, `total_transaksi=0`, periode bulan lalu, `jatuh_tempo`=hari ini+7 |
| G2 | ✅ | `status_platform` tetap `TRIAL` setelah overdue run; `billing_day` perusahaan terisi otomatis; invoice ada walau bukan hari billing |
| G3 | ✅ | `total_transaksi=2`, `total_fee_platform=35000.00`; cek juga `tagihan_platform_detail` |
| G4 | ❌ | Tidak ada baris `tagihan_platform` baru |
| G5 | ❌ (tetap 1) | Hanya dummy `0005DUMMY0001`; tidak ada invoice kedua |
| G6 | ❌ | Tidak ada baris |

Verifikasi detail per cabang (G3):

```sql
SELECT d.status_transaksi, d.jumlah_transaksi, d.total_pembayaran, d.fee_platform
FROM tagihan_platform_detail d
JOIN tagihan_platform tp ON tp.id = d.tagihan_platform_id
JOIN perusahaan p ON p.id = tp.perusahaan_id
WHERE p.nama_perusahaan = 'UJI SCHEDULER G3';
-- Diharapkan: 1 baris (status_transaksi='lunas', jumlah_transaksi=2, fee_platform=35000.00)
```

---

## Bagian C — Skenario `checkOverdueInvoices()`

Boundary cascade dievaluasi oleh `evaluateStatus()` dengan membandingkan `now()`
terhadap `platform_grace_until` → `platform_limited_until` → `platform_suspended_until`
→ `terminated_at`. Untuk memicu transisi, set boundary yang relevan di **masa lalu**.

| ID | Nama | Hasil diharapkan |
|----|------|------------------|
| O1 | Pending lewat tempo, ACTIVE | Tagihan → `overdue`; perusahaan → `GRACE_PERIOD`; boundary cascade terisi dari `jatuh_tempo` |
| O2 | GRACE habis | `status_platform` → `EXPIRED_LIMITED` |
| O3 | LIMITED habis | → `SUSPENDED` |
| O4 | SUSPENDED habis | → `TERMINATED` |
| O5 | Guard tanpa boundary | `status_platform` **tidak berubah** |
| O6 | Pending belum tempo | tetap `pending`, perusahaan tetap `ACTIVE` |

### Setup

```sql
-- =========================================================
-- O1: pending lewat tempo + perusahaan ACTIVE → overdue + GRACE_PERIOD
-- =========================================================
INSERT INTO perusahaan (nama_perusahaan, status_platform, kode_langganan, billing_day, onboarding_completed, created_at)
VALUES ('UJI SCHEDULER O1', 'ACTIVE', 'O001', EXTRACT(DAY FROM CURRENT_DATE), true, now());

INSERT INTO tagihan_platform (perusahaan_id, periode_bulan, periode_tahun, total_transaksi,
                             total_fee_platform, status, invoice_number, jatuh_tempo, created_at)
SELECT id,
       EXTRACT(MONTH FROM (CURRENT_DATE - INTERVAL '1 month')),
       EXTRACT(YEAR  FROM (CURRENT_DATE - INTERVAL '1 month')),
       0, 20000.00, 'pending', 'O001OVERDUE001', CURRENT_DATE - 1, now()
FROM perusahaan WHERE nama_perusahaan = 'UJI SCHEDULER O1';

-- =========================================================
-- O2: GRACE_PERIOD habis → EXPIRED_LIMITED
-- =========================================================
INSERT INTO perusahaan (nama_perusahaan, status_platform, kode_langganan, onboarding_completed, created_at,
                       trial_ended_at, platform_grace_until, platform_limited_until,
                       platform_suspended_until, terminated_at)
VALUES ('UJI SCHEDULER O2', 'GRACE_PERIOD', 'O002', true, now(),
        now() - INTERVAL '20 day',
        now() - INTERVAL '1 day',     -- grace sudah lewat
        now() + INTERVAL '1 month',
        now() + INTERVAL '4 month',
        now() + INTERVAL '10 month');

-- =========================================================
-- O3: EXPIRED_LIMITED habis → SUSPENDED
-- =========================================================
INSERT INTO perusahaan (nama_perusahaan, status_platform, kode_langganan, onboarding_completed, created_at,
                       trial_ended_at, platform_grace_until, platform_limited_until,
                       platform_suspended_until, terminated_at)
VALUES ('UJI SCHEDULER O3', 'EXPIRED_LIMITED', 'O003', true, now(),
        now() - INTERVAL '40 day',
        now() - INTERVAL '33 day',
        now() - INTERVAL '1 day',     -- limited sudah lewat
        now() + INTERVAL '3 month',
        now() + INTERVAL '9 month');

-- =========================================================
-- O4: SUSPENDED habis → TERMINATED
-- =========================================================
INSERT INTO perusahaan (nama_perusahaan, status_platform, kode_langganan, onboarding_completed, created_at,
                       trial_ended_at, platform_grace_until, platform_limited_until,
                       platform_suspended_until, terminated_at)
VALUES ('UJI SCHEDULER O4', 'SUSPENDED', 'O004', true, now(),
        now() - INTERVAL '200 day',
        now() - INTERVAL '193 day',
        now() - INTERVAL '163 day',
        now() - INTERVAL '1 day',     -- suspended sudah lewat
        now() - INTERVAL '1 hour');   -- terminated juga lewat

-- =========================================================
-- O5: non-ACTIVE tanpa boundary → tidak berubah (guard)
-- =========================================================
INSERT INTO perusahaan (nama_perusahaan, status_platform, kode_langganan, onboarding_completed, created_at,
                       trial_ended_at, platform_grace_until)
VALUES ('UJI SCHEDULER O5', 'GRACE_PERIOD', 'O005', true, now(), NULL, NULL);

-- =========================================================
-- O6: pending belum jatuh tempo → tidak tersentuh
-- =========================================================
INSERT INTO perusahaan (nama_perusahaan, status_platform, kode_langganan, billing_day, onboarding_completed, created_at)
VALUES ('UJI SCHEDULER O6', 'ACTIVE', 'O006', EXTRACT(DAY FROM CURRENT_DATE), true, now());

INSERT INTO tagihan_platform (perusahaan_id, periode_bulan, periode_tahun, total_transaksi,
                             total_fee_platform, status, invoice_number, jatuh_tempo, created_at)
SELECT id,
       EXTRACT(MONTH FROM (CURRENT_DATE - INTERVAL '1 month')),
       EXTRACT(YEAR  FROM (CURRENT_DATE - INTERVAL '1 month')),
       0, 20000.00, 'pending', 'O006FUTURE0001', CURRENT_DATE + 3, now()
FROM perusahaan WHERE nama_perusahaan = 'UJI SCHEDULER O6';
```

### Verifikasi `checkOverdueInvoices()`

```sql
-- Status perusahaan
SELECT nama_perusahaan, status_platform, platform_grace_until, platform_limited_until,
       platform_suspended_until, terminated_at
FROM perusahaan WHERE nama_perusahaan LIKE 'UJI SCHEDULER O%'
ORDER BY nama_perusahaan;

-- Status tagihan
SELECT p.nama_perusahaan, tp.invoice_number, tp.status, tp.jatuh_tempo
FROM tagihan_platform tp JOIN perusahaan p ON p.id = tp.perusahaan_id
WHERE p.nama_perusahaan LIKE 'UJI SCHEDULER O%'
ORDER BY p.nama_perusahaan;
```

Hasil yang diharapkan:

| Tenant | `status_platform` sesudah | Tagihan |
|--------|---------------------------|---------|
| O1 | `GRACE_PERIOD` (dari ACTIVE) | `O001OVERDUE001` → `overdue`; boundary terisi (`grace_until`=jt+7h, dst.) |
| O2 | `EXPIRED_LIMITED` | — |
| O3 | `SUSPENDED` | — |
| O4 | `TERMINATED` | — |
| O5 | `GRACE_PERIOD` (tetap, tidak berubah) | — |
| O6 | `ACTIVE` (tetap) | `O006FUTURE0001` → tetap `pending` |

---

## Bagian D — Verifikasi end-to-end & Cleanup

1. **Urutan jalan**: trigger overdue dulu (cek O1–O6), lalu generate (cek G1–G6) —
   sesuai urutan cron produksi.
2. **Konfirmasi via log**: cocokkan jumlah `X dibuat / Y dilewati` dan
   `N tagihan overdue baru, M perusahaan berpindah status` dengan ekspektasi.
3. **Konfirmasi via SQL**: jalankan query verifikasi di Bagian B & C.

### (Opsional) seed master_data untuk membuktikan fee non-default

```sql
INSERT INTO master_data (key, value, perusahaan_id, is_active, created_at, updated_at)
SELECT 'fee_platform_bill', '50000', id, 1, now(), now()
FROM perusahaan WHERE nama_perusahaan = 'UJI SCHEDULER G1';
-- Setelah re-run generate untuk tenant baru → total_fee_platform = 50000.00
```

> Catatan: `master_data` di-query oleh scheduler via `findByKey('fee_platform_bill')`
> tanpa filter perusahaan — baris pertama yang ditemukan dipakai untuk **semua** tenant
> dalam satu run. Hapus seed ini setelah uji agar tidak mengganggu skenario lain.

### Cleanup (rollback semua data uji)

```sql
DELETE FROM tagihan_platform_detail d
USING tagihan_platform tp, perusahaan p
WHERE d.tagihan_platform_id = tp.id AND tp.perusahaan_id = p.id
  AND p.nama_perusahaan LIKE 'UJI SCHEDULER%';

DELETE FROM tagihan_platform tp
USING perusahaan p
WHERE tp.perusahaan_id = p.id AND p.nama_perusahaan LIKE 'UJI SCHEDULER%';

DELETE FROM transaksi t
USING perusahaan p
WHERE t.perusahaan_id = p.id AND p.nama_perusahaan LIKE 'UJI SCHEDULER%';

DELETE FROM kendaraan k
USING perusahaan p
WHERE k.perusahaan_id = p.id AND p.nama_perusahaan LIKE 'UJI SCHEDULER%';

-- keanggotaan (join) dulu, lalu pelanggan global (by nama uji)
DELETE FROM pelanggan_perusahaan pp
USING perusahaan p
WHERE pp.perusahaan_id = p.id AND p.nama_perusahaan LIKE 'UJI SCHEDULER%';

DELETE FROM pelanggan WHERE nama LIKE 'Pelanggan G%';

DELETE FROM master_data m
USING perusahaan p
WHERE m.perusahaan_id = p.id AND p.nama_perusahaan LIKE 'UJI SCHEDULER%';

DELETE FROM cabang c
USING perusahaan p
WHERE c.perusahaan_id = p.id AND p.nama_perusahaan LIKE 'UJI SCHEDULER%';

DELETE FROM perusahaan WHERE nama_perusahaan LIKE 'UJI SCHEDULER%';
```

4. **Kembalikan cron** di `application-local.properties` ke default:

   ```properties
   scheduler.tagihan.overdue.cron=0 0 1 * * ?
   scheduler.tagihan.generate.cron=0 5 1 * * ?
   ```

---

## Catatan teknis

- Nama kolom diverifikasi dari anotasi `@Column(name=...)` pada entity, termasuk:
  `pelanggan` bersifat **global** (tanpa `perusahaan_id`, id `integer`) dan terhubung ke
  tenant via tabel join `pelanggan_perusahaan`; `kendaraan.merk` NOT NULL; serta
  `transaksi.subtotal_layanan`/`subtotal_barang` NOT NULL — semuanya sudah diisi di G3.
- `transaksi.final_total_biaya` dipakai sebagai `total_pembayaran` pada agregasi;
  `transaksi.fee_platform` dijumlahkan menjadi `total_fee_platform`.
- File sumber acuan:
  - `src/main/java/com/bengkel/mitra_bengkel/service/scheduler/TagihanSchedulerService.java`
  - `src/main/java/com/bengkel/mitra_bengkel/service/scheduler/TagihanInvoiceProcessor.java`
  - `src/main/java/com/bengkel/mitra_bengkel/service/PlatformLifecycleService.java`
  - `src/main/java/com/bengkel/mitra_bengkel/repository/TransaksiRepository.java`
