package com.eventsphere.payment;

import com.eventsphere.booking.BookingService;
import com.eventsphere.common.ApiResponse;
import com.eventsphere.security.SecurityUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final BookingService bookingService;

    public PaymentController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping("/{bookingId}/simulate-success")
    public ResponseEntity<ApiResponse<BookingService.BookingResponse>> simulateSuccess(@PathVariable Long bookingId) {
        return ResponseEntity.ok(ApiResponse.ok("Simulated payment succeeded",
                bookingService.confirmPaymentSuccess(bookingId, SecurityUtils.currentUser().userId())));
    }
}
