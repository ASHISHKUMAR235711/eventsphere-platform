package com.eventsphere.reservation;

import com.eventsphere.event.Event;
import com.eventsphere.event.EventRepository;
import com.eventsphere.event.EventStatus;
import com.eventsphere.exception.ApiException;
import com.eventsphere.seat.EventSeat;
import com.eventsphere.seat.EventSeatRepository;
import com.eventsphere.seat.SeatStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class ReservationService {
    private static final Logger log = LoggerFactory.getLogger(ReservationService.class);

    private final ReservationRepository reservationRepository;
    private final EventRepository eventRepository;
    private final EventSeatRepository eventSeatRepository;
    private final StringRedisTemplate redisTemplate;
    private final long ttlSeconds;
    private final long maxExtensionSeconds;

    public ReservationService(
            ReservationRepository reservationRepository,
            EventRepository eventRepository,
            EventSeatRepository eventSeatRepository,
            StringRedisTemplate redisTemplate,
            @Value("${eventsphere.reservation.ttl-seconds:300}") long ttlSeconds,
            @Value("${eventsphere.reservation.max-extension-seconds:120}") long maxExtensionSeconds
    ) {
        this.reservationRepository = reservationRepository;
        this.eventRepository = eventRepository;
        this.eventSeatRepository = eventSeatRepository;
        this.redisTemplate = redisTemplate;
        this.ttlSeconds = ttlSeconds;
        this.maxExtensionSeconds = maxExtensionSeconds;
    }

    public record CreateReservationRequest(Long eventId, List<Long> seatIds, Integer ticketQuantity) {}

    public record ReservationResponse(
            UUID id,
            Long eventId,
            int ticketQuantity,
            BigDecimal totalAmount,
            ReservationStatus status,
            Instant expiresAt,
            List<String> seatLabels
    ) {}

    @Transactional
    public ReservationResponse createReservation(CreateReservationRequest req, Long userId) {
        Event event = eventRepository.findByIdForUpdate(req.eventId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Event not found"));

        if (event.getStatus() != EventStatus.PUBLISHED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "EVENT_NOT_BOOKABLE", "Event is not open for booking");
        }
        LocalDateTime eventStart = LocalDateTime.of(event.getEventDate(), event.getStartTime());
        if (eventStart.isBefore(LocalDateTime.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "EVENT_ALREADY_STARTED", "Event has already started");
        }

        UUID reservationId = UUID.randomUUID();
        Instant expiresAt = Instant.now().plusSeconds(ttlSeconds);
        List<String> acquiredRedisKeys = new ArrayList<>();

        try {
            if (event.isAssignedSeating()) {
                if (req.seatIds() == null || req.seatIds().isEmpty()) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "SEATS_REQUIRED", "Please select at least one seat");
                }
                List<Long> uniqueSeatIds = req.seatIds().stream().distinct().toList();
                // Acquire Redis locks first for fast distributed contention rejection
                for (Long seatId : uniqueSeatIds) {
                    String key = "lock:seat:" + event.getId() + ":" + seatId;
                    if (!tryAcquireRedisLock(key, reservationId.toString(), ttlSeconds)) {
                        throw new ApiException(HttpStatus.CONFLICT, "SEAT_ALREADY_LOCKED", "One or more selected seats are temporarily locked");
                    }
                    acquiredRedisKeys.add(key);
                }

                List<EventSeat> seats = eventSeatRepository.findAllByEventIdAndIdInForUpdate(event.getId(), uniqueSeatIds);
                if (seats.size() != uniqueSeatIds.size()) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SEATS", "Some selected seats do not belong to this event");
                }
                for (EventSeat seat : seats) {
                    if (seat.getStatus() != SeatStatus.AVAILABLE) {
                        throw new ApiException(HttpStatus.CONFLICT, "SEAT_UNAVAILABLE", "Seat " + seat.getSeatLabel() + " is not available");
                    }
                }

                BigDecimal total = BigDecimal.ZERO;
                for (EventSeat seat : seats) {
                    seat.setStatus(SeatStatus.LOCKED);
                    total = total.add(seat.getPrice());
                }
                eventSeatRepository.saveAll(seats);

                event.setAvailableSeats(event.getAvailableSeats() - seats.size());
                eventRepository.save(event);

                Reservation reservation = new Reservation();
                reservation.setId(reservationId);
                reservation.setUserId(userId);
                reservation.setEventId(event.getId());
                reservation.setTicketQuantity(seats.size());
                reservation.setTotalAmount(total);
                reservation.setExpiresAt(expiresAt);
                reservation.setSeats(new HashSet<>(seats));
                reservationRepository.save(reservation);

                return toResponse(reservation);
            } else {
                int qty = req.ticketQuantity() != null ? req.ticketQuantity() : 0;
                if (qty <= 0) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_QUANTITY", "Ticket quantity must be at least 1");
                }
                if (event.getAvailableSeats() < qty) {
                    throw new ApiException(HttpStatus.CONFLICT, "INSUFFICIENT_SEATS", "Not enough seats available");
                }
                event.setAvailableSeats(event.getAvailableSeats() - qty);
                eventRepository.save(event);

                Reservation reservation = new Reservation();
                reservation.setId(reservationId);
                reservation.setUserId(userId);
                reservation.setEventId(event.getId());
                reservation.setTicketQuantity(qty);
                reservation.setTotalAmount(event.getTicketPrice().multiply(BigDecimal.valueOf(qty)));
                reservation.setExpiresAt(expiresAt);
                reservationRepository.save(reservation);

                return toResponse(reservation);
            }
        } catch (RuntimeException ex) {
            releaseRedisKeys(acquiredRedisKeys);
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public ReservationResponse getReservation(UUID id, Long userId) {
        Reservation res = reservationRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RESERVATION_NOT_FOUND", "Reservation not found"));
        if (!res.getUserId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Access denied");
        }
        return toResponse(res);
    }

    @Transactional
    public void releaseReservation(UUID id, Long userId) {
        Reservation res = reservationRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RESERVATION_NOT_FOUND", "Reservation not found"));
        if (!res.getUserId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Access denied");
        }
        if (res.getStatus() == ReservationStatus.ACTIVE) {
            restoreInventory(res, ReservationStatus.RELEASED);
        }
    }

    @Transactional
    public ReservationResponse extendReservation(UUID id, Long userId) {
        Reservation res = reservationRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RESERVATION_NOT_FOUND", "Reservation not found"));
        if (!res.getUserId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Access denied");
        }
        if (res.getStatus() != ReservationStatus.ACTIVE || Instant.now().isAfter(res.getExpiresAt())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "RESERVATION_EXPIRED", "Reservation is no longer active");
        }
        if (res.getExtensionCount() >= 1) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "MAX_EXTENSIONS_REACHED", "Reservation can only be extended once");
        }
        res.setExtensionCount(res.getExtensionCount() + 1);
        res.setExpiresAt(res.getExpiresAt().plusSeconds(maxExtensionSeconds));
        return toResponse(reservationRepository.save(res));
    }

    @Scheduled(fixedDelay = 30000)
    @Transactional
    public void expireStaleReservations() {
        List<Reservation> expired = reservationRepository.findByStatusAndExpiresAtBefore(ReservationStatus.ACTIVE, Instant.now());
        for (Reservation res : expired) {
            restoreInventory(res, ReservationStatus.EXPIRED);
        }
    }

    public void restoreInventory(Reservation res, ReservationStatus newStatus) {
        Event event = eventRepository.findByIdForUpdate(res.getEventId()).orElse(null);
        if (event != null) {
            event.setAvailableSeats(Math.min(event.getTotalSeats(), event.getAvailableSeats() + res.getTicketQuantity()));
            eventRepository.save(event);
        }
        if (!res.getSeats().isEmpty()) {
            List<String> keys = new ArrayList<>();
            for (EventSeat seat : res.getSeats()) {
                if (seat.getStatus() == SeatStatus.LOCKED) {
                    seat.setStatus(SeatStatus.AVAILABLE);
                }
                keys.add("lock:seat:" + res.getEventId() + ":" + seat.getId());
            }
            eventSeatRepository.saveAll(res.getSeats());
            releaseRedisKeys(keys);
        }
        res.setStatus(newStatus);
        reservationRepository.save(res);
    }

    private boolean tryAcquireRedisLock(String key, String value, long ttlSec) {
        try {
            Boolean acquired = redisTemplate.opsForValue().setIfAbsent(key, value, Duration.ofSeconds(ttlSec));
            return Boolean.TRUE.equals(acquired);
        } catch (Exception ex) {
            log.warn("Redis unavailable during seat lock, falling back to PostgreSQL pessimistic lock: {}", ex.getMessage());
            return true;
        }
    }

    private void releaseRedisKeys(List<String> keys) {
        if (keys.isEmpty()) return;
        try {
            redisTemplate.delete(keys);
        } catch (Exception ex) {
            log.warn("Failed to delete Redis keys: {}", ex.getMessage());
        }
    }

    public ReservationResponse toResponse(Reservation r) {
        List<String> labels = r.getSeats().stream().map(EventSeat::getSeatLabel).sorted().toList();
        return new ReservationResponse(r.getId(), r.getEventId(), r.getTicketQuantity(), r.getTotalAmount(), r.getStatus(), r.getExpiresAt(), labels);
    }
}
