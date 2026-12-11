package com.eventsphere.event;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

public final class EventDtos {
    private EventDtos() {}

    public record CreateEventRequest(
            @NotBlank @Size(max = 40) String eventCode,
            @NotBlank @Size(max = 255) String title,
            @NotBlank String description,
            @NotBlank String category,
            Long venueId,
            @NotBlank String venueName,
            @NotBlank String city,
            @NotBlank String state,
            String country,
            @NotNull LocalDate eventDate,
            @NotNull LocalTime startTime,
            @NotNull LocalTime endTime,
            @NotNull @DecimalMin("0.00") BigDecimal ticketPrice,
            @Min(1) int totalSeats,
            String bannerUrl,
            String organizerName,
            boolean assignedSeating,
            boolean featured
    ) {}

    public record UpdateEventRequest(
            @NotBlank @Size(max = 255) String title,
            @NotBlank String description,
            @NotBlank String category,
            @NotBlank String venueName,
            @NotBlank String city,
            @NotBlank String state,
            @NotNull LocalDate eventDate,
            @NotNull LocalTime startTime,
            @NotNull LocalTime endTime,
            @NotNull @DecimalMin("0.00") BigDecimal ticketPrice,
            String bannerUrl,
            boolean featured
    ) {}

    public record AddSeatsRequest(@Min(1) int additionalSeats) {}

    public record EventResponse(
            Long id,
            String eventCode,
            String title,
            String description,
            String category,
            Long venueId,
            String venueName,
            String city,
            String state,
            String country,
            LocalDate eventDate,
            LocalTime startTime,
            LocalTime endTime,
            BigDecimal ticketPrice,
            int totalSeats,
            int availableSeats,
            String bannerUrl,
            Long organizerId,
            String organizerName,
            boolean assignedSeating,
            EventStatus status,
            boolean featured,
            long viewCount,
            Instant createdAt,
            Instant updatedAt
    ) {}
}
