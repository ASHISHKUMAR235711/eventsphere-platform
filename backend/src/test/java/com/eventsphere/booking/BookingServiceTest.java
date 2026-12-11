package com.eventsphere.booking;

import com.eventsphere.audit.AuditLogRepository;
import com.eventsphere.event.Event;
import com.eventsphere.event.EventRepository;
import com.eventsphere.event.EventStatus;
import com.eventsphere.exception.ApiException;
import com.eventsphere.notification.NotificationRepository;
import com.eventsphere.payment.PaymentRepository;
import com.eventsphere.reservation.ReservationRepository;
import com.eventsphere.reservation.ReservationService;
import com.eventsphere.seat.EventSeatRepository;
import com.eventsphere.security.AuthenticatedUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {
    @Mock private BookingRepository bookingRepository;
    @Mock private EventRepository eventRepository;
    @Mock private ReservationRepository reservationRepository;
    @Mock private ReservationService reservationService;
    @Mock private EventSeatRepository eventSeatRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private NotificationRepository notificationRepository;
    @Mock private AuditLogRepository auditLogRepository;

    private BookingService bookingService;

    @BeforeEach
    void setUp() {
        bookingService = new BookingService(
                bookingRepository, eventRepository, reservationRepository, reservationService,
                eventSeatRepository, paymentRepository, notificationRepository, auditLogRepository
        );
    }

    @Test
    void cancelBooking_restoresInventoryExactlyOnce() {
        Booking booking = new Booking();
        booking.setUserId(10L);
        booking.setEventId(5L);
        booking.setTicketQuantity(3);
        booking.setBookingStatus(BookingStatus.CONFIRMED);
        booking.setBookingReference("ES-12345678");
        booking.setTotalAmount(new BigDecimal("1500.00"));

        Event event = new Event();
        event.setTitle("Test Concert");
        event.setTotalSeats(100);
        event.setAvailableSeats(97);
        event.setEventDate(LocalDate.now().plusDays(10));
        event.setStartTime(LocalTime.of(19, 0));
        event.setStatus(EventStatus.PUBLISHED);

        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        when(eventRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(event));
        when(bookingRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(eventRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        AuthenticatedUser actor = new AuthenticatedUser(10L, "user@test.com", UUID.randomUUID(),
                List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")));

        var res = bookingService.cancelBooking(1L, actor);
        assertEquals(BookingStatus.CANCELLED, res.bookingStatus());
        assertEquals(100, event.getAvailableSeats());
        verify(auditLogRepository).save(any());
    }

    @Test
    void cancelBooking_duplicateCancellation_throwsBadRequest() {
        Booking booking = new Booking();
        booking.setUserId(10L);
        booking.setBookingStatus(BookingStatus.CANCELLED);

        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        AuthenticatedUser actor = new AuthenticatedUser(10L, "user@test.com", UUID.randomUUID(),
                List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")));

        ApiException ex = assertThrows(ApiException.class, () -> bookingService.cancelBooking(1L, actor));
        assertEquals("ALREADY_CANCELLED", ex.getErrorCode());
    }
}
