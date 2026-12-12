# Fitur Notifikasi Antrian Customer Bengkel

## Tujuan

Memberikan informasi real-time kepada customer mengenai perkembangan antrian servis kendaraan melalui push notification (FCM) dan histori notifikasi pada aplikasi mobile.

---

## Ruang Lingkup

Fitur hanya mencakup notifikasi yang berkaitan dengan antrian servis.

Belum mencakup:

* Booking service
* Status pengerjaan kendaraan
* Reminder service
* Promo
* Loyalty/member point

---

## Arsitektur

### Backend

* Java Spring Boot sebagai pusat proses bisnis.
* Firebase Cloud Messaging (FCM) digunakan untuk push notification.
* Notifikasi disimpan ke database sebagai histori.

### Mobile

* Flutter menerima push notification dari FCM.
* Flutter menampilkan daftar histori notifikasi dari API backend.

---

## Penyimpanan Token Device

Tabel pelanggan menggunakan kolom existing:

* device_token
* device_type

Saat pelanggan login:

1. Flutter mengambil FCM Token.
2. Token dikirim ke backend.
3. Backend menyimpan token ke tabel pelanggan.
4. Token lama akan diganti (replace).

Saat pelanggan logout:

1. device_token dikosongkan (NULL).
2. Pelanggan tidak lagi menerima notifikasi.

Konsep yang digunakan adalah satu pelanggan hanya memiliki satu device aktif.

---

## Tabel Notification

Tabel notification digunakan untuk menyimpan histori notifikasi.

Kolom utama:

* id
* pelanggan_id
* title
* message
* notification_type
* reference_id
* is_read
* read_at
* sent_at
* created_at

---

## Status Antrian

Status antrian yang digunakan:

* WAITING
* CALLING
* SKIPPED
* ON_PROGRESS
* CANCEL
* DONE

---

## Trigger Notifikasi

### 1. Antrian Dibuat

Ketika customer berhasil mendapatkan nomor antrian.

Notification Type:
ANTRIAN_CREATED

Title:
Nomor Antrian Berhasil Dibuat

Message:
Nomor antrian Anda A023 berhasil dibuat.

---

### 2. Antrian Dipanggil

Ketika petugas mengubah status antrian menjadi CALLING.

Notification Type:
ANTRIAN_CALLING

Title:
Nomor Antrian Dipanggil

Message:
Nomor antrian A023 sedang dipanggil. Silakan menuju counter.

---

### 3. Antrian Terlewati

Ketika petugas mengubah status menjadi SKIPPED.

Notification Type:
ANTRIAN_SKIPPED

Title:
Nomor Antrian Terlewati

Message:
Nomor antrian A023 telah terlewati. Silakan hubungi petugas.

---

## Backend Flow

Petugas mengubah status antrian.

Contoh:

WAITING -> CALLING

Sistem akan:

1. Update status antrian.
2. Simpan data ke tabel notification.
3. Ambil device_token pelanggan.
4. Kirim push notification FCM.
5. Simpan waktu pengiriman pada kolom sent_at.

---

## Payload FCM

Data yang dikirim:

type = ANTRIAN_CALLING

referenceId = id_antrian

title = Nomor Antrian Dipanggil

message = Nomor antrian A023 sedang dipanggil.

---

## Mobile Behaviour

Ketika notifikasi ditekan:

* Buka halaman Detail Antrian.

Jika aplikasi sedang terbuka:

* Tampilkan dialog atau snackbar notifikasi.

Jika aplikasi tertutup:

* Notifikasi muncul melalui sistem operasi Android/iOS.

---

## API Mobile

GET /api/mobile/notification

Menampilkan daftar histori notifikasi pelanggan.

GET /api/mobile/notification/unread-count

Menampilkan jumlah notifikasi yang belum dibaca.

PUT /api/mobile/notification/{id}/read

Menandai notifikasi sebagai sudah dibaca.

---

## Target MVP

Versi pertama hanya mendukung:

* Nomor antrian dibuat
* Nomor antrian dipanggil
* Nomor antrian terlewati
* Histori notifikasi
* Push notification FCM
* Satu device aktif per pelanggan
