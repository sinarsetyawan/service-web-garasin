package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Penulisan histori notifikasi (sisi trigger). Pembacaan untuk mobile dilayani
 * oleh service Go yang berbagi tabel {@code notification} yang sama.
 */
@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {
}
