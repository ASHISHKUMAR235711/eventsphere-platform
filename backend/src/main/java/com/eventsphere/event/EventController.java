package com.eventsphere.event;

import com.eventsphere.common.ApiResponse;
import com.eventsphere.security.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/events")
public class EventController {
    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<EventDtos.EventResponse>>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(defaultValue = "eventDate") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir
    ) {
        Sort sort = sortDir.equalsIgnoreCase("desc") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, Math.min(size, 50), sort);
        return ResponseEntity.ok(ApiResponse.ok(eventService.listPublished(pageable)));
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<Page<EventDtos.EventResponse>>> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Boolean freeOnly,
            @RequestParam(required = false) Boolean availableOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(defaultValue = "eventDate") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir
    ) {
        Sort sort = sortDir.equalsIgnoreCase("desc") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, Math.min(size, 50), sort);
        return ResponseEntity.ok(ApiResponse.ok(eventService.search(
                q, category, city, fromDate, toDate, minPrice, maxPrice, freeOnly, availableOnly, pageable
        )));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<EventDtos.EventResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(eventService.getById(id)));
    }

    @GetMapping("/managed")
    @PreAuthorize("hasAnyRole('EVENT_MANAGER', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<Page<EventDtos.EventResponse>>> managed(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                eventService.listManagedEvents(SecurityUtils.currentUser(), PageRequest.of(page, size, Sort.by("createdAt").descending()))
        ));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('EVENT_MANAGER', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<EventDtos.EventResponse>> create(@Valid @RequestBody EventDtos.CreateEventRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Event created", eventService.create(request, SecurityUtils.currentUser())));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('EVENT_MANAGER', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<EventDtos.EventResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody EventDtos.UpdateEventRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Event updated", eventService.update(id, request, SecurityUtils.currentUser())));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('EVENT_MANAGER', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        eventService.cancelEvent(id, SecurityUtils.currentUser());
        return ResponseEntity.ok(ApiResponse.ok("Event cancelled", null));
    }

    @PostMapping("/{id}/publish")
    @PreAuthorize("hasAnyRole('EVENT_MANAGER', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<EventDtos.EventResponse>> publish(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Event published", eventService.publish(id, SecurityUtils.currentUser())));
    }

    @PostMapping("/{id}/add-seats")
    @PreAuthorize("hasAnyRole('EVENT_MANAGER', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<EventDtos.EventResponse>> addSeats(
            @PathVariable Long id,
            @Valid @RequestBody EventDtos.AddSeatsRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Seats added",
                eventService.addSeats(id, request.additionalSeats(), SecurityUtils.currentUser())));
    }
}
