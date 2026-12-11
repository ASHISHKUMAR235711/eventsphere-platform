package com.eventsphere.booking;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    Page<Booking> findByUserIdOrderByBookedAtDesc(Long userId, Pageable pageable);
    Page<Booking> findByEventIdOrderByBookedAtDesc(Long eventId, Pageable pageable);
    Optional<Booking> findByQrCodeToken(String qrCodeToken);
    Optional<Booking> findByBookingReference(String bookingReference);
}
