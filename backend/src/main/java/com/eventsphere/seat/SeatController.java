package com.eventsphere.seat;

import com.eventsphere.common.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/events/{eventId}/seats")
public class SeatController {
    private final EventSeatRepository eventSeatRepository;

    public SeatController(EventSeatRepository eventSeatRepository) {
        this.eventSeatRepository = eventSeatRepository;
    }

    public record EventSeatDto(Long id, String seatLabel, String sectionName, BigDecimal price, SeatStatus status) {}

    @GetMapping
    public ResponseEntity<ApiResponse<List<EventSeatDto>>> getSeats(@PathVariable Long eventId) {
        List<EventSeatDto> seats = eventSeatRepository.findByEventIdOrderBySectionNameAscSeatLabelAsc(eventId)
                .stream()
                .map(s -> new EventSeatDto(s.getId(), s.getSeatLabel(), s.getSectionName(), s.getPrice(), s.getStatus()))
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(seats));
    }
}
