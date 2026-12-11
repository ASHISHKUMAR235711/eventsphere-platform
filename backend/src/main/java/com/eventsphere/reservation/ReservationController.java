package com.eventsphere.reservation;

import com.eventsphere.common.ApiResponse;
import com.eventsphere.security.SecurityUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {
    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ReservationService.ReservationResponse>> create(
            @RequestBody ReservationService.CreateReservationRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Seats reserved", reservationService.createReservation(request, SecurityUtils.currentUser().userId())));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ReservationService.ReservationResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(reservationService.getReservation(id, SecurityUtils.currentUser().userId())));
    }

    @PostMapping("/{id}/release")
    public ResponseEntity<ApiResponse<Void>> release(@PathVariable UUID id) {
        reservationService.releaseReservation(id, SecurityUtils.currentUser().userId());
        return ResponseEntity.ok(ApiResponse.ok("Reservation released", null));
    }

    @PostMapping("/{id}/extend")
    public ResponseEntity<ApiResponse<ReservationService.ReservationResponse>> extend(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok("Reservation extended",
                reservationService.extendReservation(id, SecurityUtils.currentUser().userId())));
    }
}
