package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.BookingServiceLayanan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BookingServiceLayananRepository extends JpaRepository<BookingServiceLayanan, Long> {

    List<BookingServiceLayanan> findByBookingServiceIdOrderByIdAsc(Long bookingServiceId);

    List<BookingServiceLayanan> findByBookingServiceIdIn(List<Long> bookingServiceIds);
}
