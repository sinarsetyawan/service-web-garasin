# Service Reminder Concept

## Tujuan

Membangun sistem reminder servis kendaraan yang:

* Akurat per komponen/barang.
* Mendukung histori servis.
* Mendukung servis di bengkel lain.
* Mudah diintegrasikan dengan FCM Notification.
* Tidak memerlukan struktur database yang terlalu kompleks.

---

# Konsep Dasar

Reminder tidak dihitung berdasarkan servis terakhir kendaraan.

Reminder dihitung berdasarkan barang/komponen yang terakhir diganti.

Contoh:

| Barang       | Interval  |
| ------------ | --------- |
| Oli Mesin    | 5.000 KM  |
| Filter Oli   | 10.000 KM |
| Filter Udara | 20.000 KM |
| Ban          | 50.000 KM |
| Aki          | 36 Bulan  |

Karena setiap komponen memiliki umur pakai yang berbeda.

---

# Struktur Master Barang

```sql
barang
------
id
nama_barang
is_reminder
interval_km
interval_bulan
```

Contoh:

| id | nama_barang  | is_reminder | interval_km |
| -- | ------------ | ----------- | ----------- |
| 1  | Oli Mesin    | true        | 5000        |
| 2  | Filter Oli   | true        | 10000       |
| 3  | Filter Udara | true        | 20000       |

Barang yang tidak membutuhkan reminder:

```text
Baut
Mur
Kabel
Lampu Interior
```

Dapat menggunakan:

```text
is_reminder = false
```

---

# Struktur Transaksi Barang

```sql
transaksi_barang
----------------
id
transaksi_id
kendaraan_id
barang_id

km_service
km_reminder

status_reminder

created_at
```

Keterangan:

| Field           | Fungsi                            |
| --------------- | --------------------------------- |
| km_service      | KM kendaraan saat barang dipasang |
| km_reminder     | Target KM penggantian berikutnya  |
| status_reminder | Status reminder                   |

---

# Status Reminder

## OPEN

Reminder masih aktif.

Contoh:

```text
Oli Mesin
KM Service : 15.000
KM Reminder : 20.000
Status : OPEN
```

---

## DONE

Barang sudah diganti kembali di bengkel.

Contoh:

```text
20.000 KM
Ganti Oli Mesin lagi
```

Record lama:

```text
Status = DONE
```

Record baru:

```text
KM Service : 20.000
KM Reminder : 25.000
Status : OPEN
```

---

## DISMISS

Customer sudah menangani reminder di luar bengkel atau ingin mengabaikannya.

Contoh:

```text
Customer sudah ganti oli di bengkel lain.
```

Maka:

```text
Status = DISMISS
```

Reminder tidak akan muncul lagi.

---

# Perhitungan Reminder

Saat transaksi terjadi:

```text
KM Kendaraan = 15.000
Barang = Oli Mesin
Interval = 5.000 KM
```

Maka:

```text
km_reminder = 15.000 + 5.000
```

Hasil:

```text
km_reminder = 20.000
```

Perhitungan dilakukan otomatis dari master barang.

Petugas bengkel tidak perlu mengisi manual.

---

# Reminder Aktif

Reminder aktif adalah record:

```sql
status_reminder = 'OPEN'
```

dan

```sql
km_kendaraan >= km_reminder
```

Contoh:

```text
KM Kendaraan Saat Ini = 20.500
KM Reminder = 20.000
```

Maka:

```text
Terlambat 500 KM
```

---

# Saat Barang Diganti Lagi

Misal:

```text
15.000 KM
Oli Mesin
Reminder 20.000
Status OPEN
```

Kemudian customer servis lagi:

```text
20.000 KM
Ganti Oli Mesin
```

Langkah:

1. Update record lama menjadi DONE.
2. Insert record baru.

Hasil:

```text
Record Lama
15.000 -> 20.000
DONE

Record Baru
20.000 -> 25.000
OPEN
```

---

# Servis di Bengkel Lain

Sistem tidak dapat mengetahui servis yang dilakukan di luar bengkel.

Solusi:

Sediakan aksi:

```text
[Sudah Diganti]
```

atau

```text
[Abaikan Reminder]
```

Ketika dipilih:

```text
status_reminder = DISMISS
```

Sehingga reminder tidak muncul terus menerus.

---

# FCM Notification

Contoh notifikasi:

```text
Oli Mesin Sudah Jatuh Tempo

Kendaraan:
AD 1234 XX

KM Saat Ini:
20.500

Disarankan melakukan penggantian oli.
```

Action:

```text
[Booking Servis]
[Lihat Detail]
```

---

# Dashboard Kendaraan

Contoh tampilan:

```text
Toyota Avanza
AD 1234 XX

⚠ Oli Mesin
Terlambat 500 KM

⚠ Filter Oli
Terlambat 2.000 KM

✓ Filter Udara
Masih 8.000 KM lagi
```

---

# Kesimpulan

1. Reminder dihitung per barang, bukan per servis kendaraan.
2. Interval diambil dari master barang.
3. km_reminder dihitung otomatis saat transaksi.
4. Hanya reminder OPEN yang dianggap aktif.
5. Jika diganti kembali di bengkel, record lama menjadi DONE.
6. Jika ditangani di luar bengkel, record menjadi DISMISS.
7. Histori tetap tersimpan dan dapat digunakan untuk analisis maupun notifikasi FCM.
8. Struktur ini sederhana, mudah diimplementasikan, dan cukup kuat untuk kebutuhan aplikasi bengkel skala kecil hingga menengah.
