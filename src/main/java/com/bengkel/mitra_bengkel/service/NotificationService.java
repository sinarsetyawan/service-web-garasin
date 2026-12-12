package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.constant.AntrianStatus;
import com.bengkel.mitra_bengkel.entity.Antrian;
import com.bengkel.mitra_bengkel.entity.Notification;
import com.bengkel.mitra_bengkel.entity.Pelanggan;
import com.bengkel.mitra_bengkel.entity.Penjualan;
import com.bengkel.mitra_bengkel.entity.Transaksi;
import com.bengkel.mitra_bengkel.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Menulis histori notifikasi antrian + mengirim push FCM saat status berubah.
 *
 * <p>Service ini hanya bertanggung jawab pada sisi <b>trigger</b> (dipanggil
 * dari {@code AntrianService} ketika petugas mengubah status lewat web). Sisi
 * baca untuk aplikasi mobile (inbox, unread, mark-read, device token) dilayani
 * oleh service Go ({@code mitra-bengkel}) yang berbagi database yang sama.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    public static final String TYPE_CREATED = "ANTRIAN_CREATED";
    public static final String TYPE_CALLING = "ANTRIAN_CALLING";
    public static final String TYPE_ON_PROGRESS = "ANTRIAN_ON_PROGRESS";
    public static final String TYPE_DONE = "ANTRIAN_DONE";
    public static final String TYPE_SKIPPED = "ANTRIAN_SKIPPED";
    public static final String TYPE_CANCEL = "ANTRIAN_CANCEL";
    public static final String TYPE_WAITING = "ANTRIAN_WAITING";
    public static final String TYPE_PROMO_PUBLISHED = "PROMO_PUBLISHED";
    public static final String TYPE_TRANSAKSI_LUNAS = "TRANSAKSI_LUNAS";
    public static final String TYPE_PENJUALAN_LUNAS = "PENJUALAN_LUNAS";

    private final NotificationRepository notificationRepository;
    private final FcmService fcmService;

    /**
     * Simpan histori notifikasi promo untuk seorang pelanggan + kirim push FCM (best-effort).
     */
    public void notifyPromo(Pelanggan pelanggan, Long promoId, String title, String message) {
        Notification notif = Notification.builder()
                .pelangganId(pelanggan.getId())
                .title(title)
                .message(message)
                .notificationType(TYPE_PROMO_PUBLISHED)
                .referenceId(String.valueOf(promoId))
                .isRead(false)
                .sentAt(LocalDateTime.now())
                .build();
        notificationRepository.save(notif);

        fcmService.send(pelanggan.getDeviceToken(), title, message,
                TYPE_PROMO_PUBLISHED, String.valueOf(promoId));
    }

    /**
     * Simpan histori notifikasi + kirim push FCM untuk perubahan status antrian.
     * Aman dipanggil dalam transaksi antrian: FcmService bersifat best-effort.
     */
    public void notifyAntrian(Antrian antrian, String type) {
        Pelanggan pelanggan = antrian.getPelanggan();
        if (pelanggan == null) {
            log.warn("notifyAntrian dilewati: antrian {} tidak punya pelanggan", antrian.getId());
            return;
        }

        String nomor = antrian.getNomorAntrian();
        String title;
        String message;
        switch (type) {
            case TYPE_CREATED -> {
                title = "Nomor Antrian Berhasil Dibuat";
                message = "Nomor antrian Anda " + nomor + " berhasil dibuat.";
            }
            case TYPE_CALLING -> {
                title = "Nomor Antrian Dipanggil";
                message = buildCallingMessage(antrian, nomor);
            }
            case TYPE_ON_PROGRESS -> {
                title = "Antrian Sedang Dikerjakan";
                message = "Antrian " + nomor + " sedang dikerjakan.";
            }
            case TYPE_DONE -> {
                title = "Antrian Selesai";
                message = "Antrian " + nomor + " telah selesai. Terima kasih!";
            }
            case TYPE_SKIPPED -> {
                title = "Nomor Antrian Terlewati";
                message = "Nomor antrian " + nomor + " telah terlewati. Silakan hubungi petugas.";
            }
            case TYPE_CANCEL -> {
                title = "Antrian Dibatalkan";
                message = "Antrian " + nomor + " dibatalkan.";
            }
            case TYPE_WAITING -> {
                title = "Antrian Menunggu";
                message = "Antrian " + nomor + " kembali ke antrean menunggu.";
            }
            default -> {
                log.warn("notifyAntrian: type tidak dikenal '{}'", type);
                return;
            }
        }

        Notification notif = Notification.builder()
                .pelangganId(pelanggan.getId())
                .title(title)
                .message(message)
                .notificationType(type)
                .referenceId(String.valueOf(antrian.getId()))
                .isRead(false)
                .sentAt(LocalDateTime.now())
                .build();
        notificationRepository.save(notif);
        log.info("Notifikasi tersimpan: pelangganId={}, type={}, antrianId={}",
                pelanggan.getId(), type, antrian.getId());

        fcmService.send(pelanggan.getDeviceToken(), title, message, type, String.valueOf(antrian.getId()));
    }

    /**
     * Kirim notifikasi FCM saat status antrian berubah (dipanggil dari update).
     */
    public void notifyAntrianStatusChange(Antrian antrian, String newStatus) {
        String type = resolveNotificationType(newStatus);
        if (type == null) {
            log.warn("notifyAntrianStatusChange: status tidak dikenal '{}'", newStatus);
            return;
        }
        notifyAntrian(antrian, type);
    }

    private static String resolveNotificationType(String status) {
        if (status == null) {
            return null;
        }
        return switch (status) {
            case AntrianStatus.WAITING -> TYPE_WAITING;
            case AntrianStatus.CALLING -> TYPE_CALLING;
            case AntrianStatus.ON_PROGRESS -> TYPE_ON_PROGRESS;
            case AntrianStatus.DONE -> TYPE_DONE;
            case AntrianStatus.SKIPPED -> TYPE_SKIPPED;
            case AntrianStatus.CANCEL -> TYPE_CANCEL;
            default -> null;
        };
    }

    private static String buildCallingMessage(Antrian antrian, String nomor) {
        if (antrian.getLoket() != null && antrian.getLoket().getNomorLoket() != null) {
            return "Nomor antrian " + nomor + " sedang dipanggil. Silakan menuju loket "
                    + antrian.getLoket().getNomorLoket() + ".";
        }
        return "Nomor antrian " + nomor + " sedang dipanggil. Silakan menuju counter.";
    }

    /**
     * Simpan histori notifikasi + kirim push FCM saat transaksi servis lunas.
     */
    public void notifyTransaksiLunas(Transaksi transaksi) {
        Pelanggan pelanggan = transaksi.getPelanggan();
        if (pelanggan == null) {
            log.warn("notifyTransaksiLunas dilewati: transaksi {} tidak punya pelanggan", transaksi.getId());
            return;
        }

        String title = "Pembayaran Servis Diterima";
        String message = "Transaksi servis " + transaksi.getKodeTransaksi() + " telah lunas. Terima kasih!";

        Notification notif = Notification.builder()
                .pelangganId(pelanggan.getId())
                .title(title)
                .message(message)
                .notificationType(TYPE_TRANSAKSI_LUNAS)
                .referenceId(String.valueOf(transaksi.getId()))
                .isRead(false)
                .sentAt(LocalDateTime.now())
                .build();
        notificationRepository.save(notif);

        fcmService.send(pelanggan.getDeviceToken(), title, message,
                TYPE_TRANSAKSI_LUNAS, String.valueOf(transaksi.getId()));
    }

    /**
     * Simpan histori notifikasi + kirim push FCM saat transaksi penjualan lunas.
     */
    public void notifyPenjualanLunas(Penjualan penjualan) {
        Pelanggan pelanggan = penjualan.getPelanggan();
        if (pelanggan == null) {
            log.warn("notifyPenjualanLunas dilewati: penjualan {} tidak punya pelanggan", penjualan.getId());
            return;
        }

        String title = "Pembayaran Penjualan Diterima";
        String message = "Transaksi penjualan " + penjualan.getNoFaktur() + " telah lunas. Terima kasih!";

        Notification notif = Notification.builder()
                .pelangganId(pelanggan.getId())
                .title(title)
                .message(message)
                .notificationType(TYPE_PENJUALAN_LUNAS)
                .referenceId(String.valueOf(penjualan.getId()))
                .isRead(false)
                .sentAt(LocalDateTime.now())
                .build();
        notificationRepository.save(notif);

        fcmService.send(pelanggan.getDeviceToken(), title, message,
                TYPE_PENJUALAN_LUNAS, String.valueOf(penjualan.getId()));
    }
}
