package com.eventsphere.analytics;

import com.eventsphere.booking.Booking;
import com.eventsphere.booking.BookingRepository;
import com.eventsphere.common.ApiResponse;
import com.eventsphere.event.Event;
import com.eventsphere.event.EventRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/analytics")
@PreAuthorize("hasAnyRole('EVENT_MANAGER', 'SUPER_ADMIN')")
public class AnalyticsController {
    private final EventRepository eventRepository;
    private final BookingRepository bookingRepository;

    public AnalyticsController(EventRepository eventRepository, BookingRepository bookingRepository) {
        this.eventRepository = eventRepository;
        this.bookingRepository = bookingRepository;
    }

    @GetMapping("/overview")
    public ResponseEntity<ApiResponse<Map<String, Object>>> overview() {
        List<Event> events = eventRepository.findAll();
        List<Booking> bookings = bookingRepository.findAll();

        BigDecimal revenue = bookings.stream()
                .filter(b -> b.getBookingStatus().name().equals("CONFIRMED"))
                .map(Booking::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        int ticketsSold = bookings.stream()
                .filter(b -> b.getBookingStatus().name().equals("CONFIRMED"))
                .mapToInt(Booking::getTicketQuantity)
                .sum();

        Map<String, Long> byCategory = events.stream()
                .collect(Collectors.groupingBy(Event::getCategory, Collectors.counting()));

        Map<String, Long> byCity = events.stream()
                .collect(Collectors.groupingBy(Event::getCity, Collectors.counting()));

        return ResponseEntity.ok(ApiResponse.ok(Map.of(
                "totalEvents", events.size(),
                "totalBookings", bookings.size(),
                "ticketsSold", ticketsSold,
                "totalRevenue", revenue,
                "eventsByCategory", byCategory,
                "eventsByCity", byCity
        )));
    }
}
