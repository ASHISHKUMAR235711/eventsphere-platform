package com.eventsphere.booking;

import com.eventsphere.common.ApiResponse;
import com.eventsphere.security.SecurityUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class BookingController {
    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping("/events/{id}/book")
    public ResponseEntity<ApiResponse<BookingService.BookingResponse>> bookEvent(
            @PathVariable Long id,
            @RequestBody BookingService.BookEventRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Booking initiated",
                        bookingService.directBookEvent(id, request, SecurityUtils.currentUser().userId())));
    }

    @GetMapping("/bookings/me")
    public ResponseEntity<ApiResponse<Page<BookingService.BookingResponse>>> myBookings(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                bookingService.getMyBookings(SecurityUtils.currentUser().userId(), PageRequest.of(page, size))
        ));
    }

    @GetMapping("/bookings/{id}")
    public ResponseEntity<ApiResponse<BookingService.BookingResponse>> getBooking(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(bookingService.getBooking(id, SecurityUtils.currentUser())));
    }

    @PostMapping("/bookings/{id}/cancel")
    public ResponseEntity<ApiResponse<BookingService.BookingResponse>> cancelBooking(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Booking cancelled",
                bookingService.cancelBooking(id, SecurityUtils.currentUser())));
    }

    @GetMapping("/bookings/{id}/ticket")
    public ResponseEntity<byte[]> downloadTicket(@PathVariable Long id) {
        byte[] pdf = bookingService.generateTicketPdf(id, SecurityUtils.currentUser());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=eventsphere-ticket-" + id + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @PostMapping("/bookings/validate-qr")
    @PreAuthorize("hasAnyRole('EVENT_MANAGER', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<BookingService.BookingResponse>> validateQr(@RequestParam String token) {
        return ResponseEntity.ok(ApiResponse.ok("Ticket checked in", bookingService.validateQrCheckIn(token)));
    }
}
