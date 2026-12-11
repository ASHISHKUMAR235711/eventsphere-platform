package com.eventsphere.booking;

import com.eventsphere.audit.AuditLog;
import com.eventsphere.audit.AuditLogRepository;
import com.eventsphere.event.Event;
import com.eventsphere.event.EventRepository;
import com.eventsphere.event.EventStatus;
import com.eventsphere.exception.ApiException;
import com.eventsphere.notification.Notification;
import com.eventsphere.notification.NotificationRepository;
import com.eventsphere.payment.Payment;
import com.eventsphere.payment.PaymentRepository;
import com.eventsphere.payment.PaymentStatus;
import com.eventsphere.reservation.Reservation;
import com.eventsphere.reservation.ReservationRepository;
import com.eventsphere.reservation.ReservationService;
import com.eventsphere.reservation.ReservationStatus;
import com.eventsphere.seat.EventSeat;
import com.eventsphere.seat.EventSeatRepository;
import com.eventsphere.seat.SeatStatus;
import com.eventsphere.security.AuthenticatedUser;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.lowagie.text.Document;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class BookingService {
    private final BookingRepository bookingRepository;
    private final EventRepository eventRepository;
    private final ReservationRepository reservationRepository;
    private final ReservationService reservationService;
    private final EventSeatRepository eventSeatRepository;
    private final PaymentRepository paymentRepository;
    private final NotificationRepository notificationRepository;
    private final AuditLogRepository auditLogRepository;

    public BookingService(
            BookingRepository bookingRepository,
            EventRepository eventRepository,
            ReservationRepository reservationRepository,
            ReservationService reservationService,
            EventSeatRepository eventSeatRepository,
            PaymentRepository paymentRepository,
            NotificationRepository notificationRepository,
            AuditLogRepository auditLogRepository
    ) {
        this.bookingRepository = bookingRepository;
        this.eventRepository = eventRepository;
        this.reservationRepository = reservationRepository;
        this.reservationService = reservationService;
        this.eventSeatRepository = eventSeatRepository;
        this.paymentRepository = paymentRepository;
        this.notificationRepository = notificationRepository;
        this.auditLogRepository = auditLogRepository;
    }

    public record BookEventRequest(UUID reservationId, Integer ticketQuantity, String promoCode) {}

    public record BookingResponse(
            Long id,
            String bookingReference,
            Long eventId,
            String eventTitle,
            int ticketQuantity,
            BigDecimal totalAmount,
            PaymentStatus paymentStatus,
            BookingStatus bookingStatus,
            String qrCodeToken,
            boolean checkedIn,
            Instant bookedAt,
            Instant cancelledAt
    ) {}

    @Transactional
    public BookingResponse createBookingFromReservation(UUID reservationId, Long userId) {
        Reservation res = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RESERVATION_NOT_FOUND", "Reservation not found"));
        if (!res.getUserId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Access denied");
        }
        if (res.getStatus() != ReservationStatus.ACTIVE || Instant.now().isAfter(res.getExpiresAt())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "RESERVATION_EXPIRED", "Reservation has expired");
        }

        Event event = eventRepository.findByIdForUpdate(res.getEventId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Event not found"));

        Booking booking = new Booking();
        booking.setBookingReference("ES-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        booking.setUserId(userId);
        booking.setEventId(event.getId());
        booking.setReservationId(res.getId());
        booking.setTicketQuantity(res.getTicketQuantity());
        booking.setUnitPrice(event.getTicketPrice());
        booking.setTotalAmount(res.getTotalAmount());
        booking.setPaymentStatus(PaymentStatus.INITIATED);
        booking.setBookingStatus(BookingStatus.PENDING);
        booking.setQrCodeToken(UUID.randomUUID().toString());
        bookingRepository.save(booking);

        Payment payment = new Payment();
        payment.setBookingId(booking.getId());
        payment.setUserId(userId);
        payment.setAmount(booking.getTotalAmount());
        payment.setStatus(PaymentStatus.INITIATED);
        payment.setSimulated(true);
        paymentRepository.save(payment);

        return toResponse(booking, event.getTitle());
    }

    @Transactional
    public BookingResponse directBookEvent(Long eventId, BookEventRequest req, Long userId) {
        if (req.reservationId() != null) {
            return createBookingFromReservation(req.reservationId(), userId);
        }
        int qty = req.ticketQuantity() != null ? req.ticketQuantity() : 1;
        var res = reservationService.createReservation(
                new ReservationService.CreateReservationRequest(eventId, null, qty),
                userId
        );
        return createBookingFromReservation(res.id(), userId);
    }

    @Transactional
    public BookingResponse confirmPaymentSuccess(Long bookingId, Long userId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found"));
        if (!booking.getUserId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Access denied");
        }
        if (booking.getBookingStatus() == BookingStatus.CONFIRMED) {
            Event evt = eventRepository.findById(booking.getEventId()).orElseThrow();
            return toResponse(booking, evt.getTitle());
        }

        booking.setPaymentStatus(PaymentStatus.SUCCESS);
        booking.setBookingStatus(BookingStatus.CONFIRMED);
        bookingRepository.save(booking);

        paymentRepository.findByBookingId(booking.getId()).ifPresent(p -> {
            p.setStatus(PaymentStatus.SUCCESS);
            p.setGatewayReference("SIM-PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
            paymentRepository.save(p);
        });

        if (booking.getReservationId() != null) {
            reservationRepository.findById(booking.getReservationId()).ifPresent(res -> {
                res.setStatus(ReservationStatus.COMPLETED);
                reservationRepository.save(res);
                for (EventSeat seat : res.getSeats()) {
                    seat.setStatus(SeatStatus.BOOKED);
                }
                eventSeatRepository.saveAll(res.getSeats());
            });
        }

        Event event = eventRepository.findById(booking.getEventId()).orElseThrow();
        if (event.getAvailableSeats() == 0) {
            event.setStatus(EventStatus.SOLD_OUT);
            eventRepository.save(event);
        }

        Notification n = new Notification();
        n.setUserId(userId);
        n.setType("BOOKING_CONFIRMED");
        n.setTitle("Booking Confirmed: " + event.getTitle());
        n.setMessage("Your booking " + booking.getBookingReference() + " for " + booking.getTicketQuantity() + " ticket(s) is confirmed.");
        n.setReferenceId(booking.getBookingReference());
        notificationRepository.save(n);

        return toResponse(booking, event.getTitle());
    }

    @Transactional
    public BookingResponse cancelBooking(Long bookingId, AuthenticatedUser actor) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found"));
        boolean isAdmin = actor.authorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN"));
        if (!isAdmin && !booking.getUserId().equals(actor.userId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You do not own this booking");
        }
        if (booking.getBookingStatus() == BookingStatus.CANCELLED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ALREADY_CANCELLED", "Booking is already cancelled");
        }

        Event event = eventRepository.findByIdForUpdate(booking.getEventId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Event not found"));
        if (LocalDateTime.of(event.getEventDate(), event.getStartTime()).isBefore(LocalDateTime.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "EVENT_STARTED", "Cannot cancel booking after event has started");
        }

        booking.setBookingStatus(BookingStatus.CANCELLED);
        booking.setPaymentStatus(PaymentStatus.REFUNDED);
        booking.setCancelledAt(Instant.now());
        booking.setCancellationReason("Cancelled by user");
        bookingRepository.save(booking);

        event.setAvailableSeats(Math.min(event.getTotalSeats(), event.getAvailableSeats() + booking.getTicketQuantity()));
        if (event.getStatus() == EventStatus.SOLD_OUT && event.getAvailableSeats() > 0) {
            event.setStatus(EventStatus.PUBLISHED);
        }
        eventRepository.save(event);

        if (booking.getReservationId() != null) {
            reservationRepository.findById(booking.getReservationId()).ifPresent(res -> {
                for (EventSeat seat : res.getSeats()) {
                    seat.setStatus(SeatStatus.AVAILABLE);
                }
                eventSeatRepository.saveAll(res.getSeats());
            });
        }

        AuditLog log = new AuditLog();
        log.setActorUserId(actor.userId());
        log.setActorEmail(actor.email());
        log.setAction("BOOKING_CANCELLED");
        log.setEntityType("BOOKING");
        log.setEntityId(String.valueOf(booking.getId()));
        log.setDetails("Cancelled booking " + booking.getBookingReference());
        auditLogRepository.save(log);

        return toResponse(booking, event.getTitle());
    }

    @Transactional(readOnly = true)
    public Page<BookingResponse> getMyBookings(Long userId, Pageable pageable) {
        return bookingRepository.findByUserIdOrderByBookedAtDesc(userId, pageable)
                .map(b -> {
                    String title = eventRepository.findById(b.getEventId()).map(Event::getTitle).orElse("Event");
                    return toResponse(b, title);
                });
    }

    @Transactional(readOnly = true)
    public BookingResponse getBooking(Long id, AuthenticatedUser actor) {
        Booking b = bookingRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found"));
        boolean isAdmin = actor.authorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN"));
        if (!isAdmin && !b.getUserId().equals(actor.userId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Access denied");
        }
        String title = eventRepository.findById(b.getEventId()).map(Event::getTitle).orElse("Event");
        return toResponse(b, title);
    }

    @Transactional
    public BookingResponse validateQrCheckIn(String qrToken) {
        Booking b = bookingRepository.findByQrCodeToken(qrToken)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "INVALID_QR", "Invalid ticket QR code"));
        if (b.getBookingStatus() != BookingStatus.CONFIRMED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "BOOKING_NOT_CONFIRMED", "Booking is not confirmed");
        }
        if (b.isCheckedIn()) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_CHECKED_IN", "Ticket already checked in");
        }
        b.setCheckedIn(true);
        b.setCheckedInAt(Instant.now());
        bookingRepository.save(b);
        String title = eventRepository.findById(b.getEventId()).map(Event::getTitle).orElse("Event");
        return toResponse(b, title);
    }

    public byte[] generateTicketPdf(Long bookingId, AuthenticatedUser actor) {
        Booking b = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found"));
        boolean isAdmin = actor.authorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN"));
        if (!isAdmin && !b.getUserId().equals(actor.userId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Access denied");
        }
        Event event = eventRepository.findById(b.getEventId()).orElseThrow();

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document doc = new Document();
            PdfWriter.getInstance(doc, baos);
            doc.open();
            doc.add(new Paragraph("EventSphere — Official E-Ticket", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18)));
            doc.add(new Paragraph("Booking Reference: " + b.getBookingReference()));
            doc.add(new Paragraph("Event: " + event.getTitle()));
            doc.add(new Paragraph("Venue: " + event.getVenueName() + ", " + event.getCity()));
            doc.add(new Paragraph("Date: " + event.getEventDate() + " | Time: " + event.getStartTime()));
            doc.add(new Paragraph("Tickets: " + b.getTicketQuantity() + " | Total Paid: INR " + b.getTotalAmount()));
            doc.add(new Paragraph("Status: " + b.getBookingStatus()));

            QRCodeWriter qrWriter = new QRCodeWriter();
            BitMatrix matrix = qrWriter.encode(b.getQrCodeToken(), BarcodeFormat.QR_CODE, 160, 160);
            ByteArrayOutputStream qrOut = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", qrOut);
            Image qrImage = Image.getInstance(qrOut.toByteArray());
            doc.add(qrImage);
            doc.close();
            return baos.toByteArray();
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "PDF_ERROR", "Failed to generate ticket PDF");
        }
    }

    private BookingResponse toResponse(Booking b, String eventTitle) {
        return new BookingResponse(
                b.getId(), b.getBookingReference(), b.getEventId(), eventTitle,
                b.getTicketQuantity(), b.getTotalAmount(), b.getPaymentStatus(),
                b.getBookingStatus(), b.getQrCodeToken(), b.isCheckedIn(),
                b.getBookedAt(), b.getCancelledAt()
        );
    }
}
