package com.eventsphere.event;

import com.eventsphere.exception.ApiException;
import com.eventsphere.security.AuthenticatedUser;
import com.eventsphere.user.User;
import com.eventsphere.user.UserRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class EventService {
    private final EventRepository eventRepository;
    private final UserRepository userRepository;

    public EventService(EventRepository eventRepository, UserRepository userRepository) {
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public Page<EventDtos.EventResponse> listPublished(Pageable pageable) {
        Specification<Event> spec = (root, query, cb) -> cb.equal(root.get("status"), EventStatus.PUBLISHED);
        return eventRepository.findAll(spec, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<EventDtos.EventResponse> search(
            String q, String category, String city,
            LocalDate fromDate, LocalDate toDate,
            BigDecimal minPrice, BigDecimal maxPrice,
            Boolean freeOnly, Boolean availableOnly,
            Pageable pageable
    ) {
        Specification<Event> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("status"), EventStatus.PUBLISHED));

            if (q != null && !q.isBlank()) {
                String pattern = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(root.get("eventCode")), pattern),
                        cb.like(cb.lower(root.get("venueName")), pattern),
                        cb.like(cb.lower(root.get("city")), pattern),
                        cb.like(cb.lower(root.get("organizerName")), pattern)
                ));
            }
            if (category != null && !category.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("category")), category.trim().toLowerCase(Locale.ROOT)));
            }
            if (city != null && !city.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("city")), city.trim().toLowerCase(Locale.ROOT)));
            }
            if (fromDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("eventDate"), fromDate));
            }
            if (toDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("eventDate"), toDate));
            }
            if (minPrice != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("ticketPrice"), minPrice));
            }
            if (maxPrice != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("ticketPrice"), maxPrice));
            }
            if (Boolean.TRUE.equals(freeOnly)) {
                predicates.add(cb.equal(root.get("ticketPrice"), BigDecimal.ZERO));
            }
            if (Boolean.TRUE.equals(availableOnly)) {
                predicates.add(cb.greaterThan(root.get("availableSeats"), 0));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return eventRepository.findAll(spec, pageable).map(this::toResponse);
    }

    @Transactional
    public EventDtos.EventResponse getById(Long id) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Event not found"));
        event.setViewCount(event.getViewCount() + 1);
        return toResponse(eventRepository.save(event));
    }

    @Transactional
    public EventDtos.EventResponse create(EventDtos.CreateEventRequest req, AuthenticatedUser actor) {
        if (eventRepository.existsByEventCodeIgnoreCase(req.eventCode().trim())) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_EVENT_CODE", "Event code already exists");
        }
        if (req.eventDate().isBefore(LocalDate.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "PAST_EVENT_DATE", "Event date cannot be in the past");
        }
        User organizer = userRepository.findById(actor.userId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Organizer not found"));

        Event e = new Event();
        e.setEventCode(req.eventCode().trim().toUpperCase(Locale.ROOT));
        e.setTitle(req.title().trim());
        e.setDescription(req.description().trim());
        e.setCategory(req.category().trim());
        e.setVenueId(req.venueId());
        e.setVenueName(req.venueName().trim());
        e.setCity(req.city().trim());
        e.setState(req.state().trim());
        e.setCountry(req.country() != null && !req.country().isBlank() ? req.country().trim() : "India");
        e.setEventDate(req.eventDate());
        e.setStartTime(req.startTime());
        e.setEndTime(req.endTime());
        e.setTicketPrice(req.ticketPrice());
        e.setTotalSeats(req.totalSeats());
        e.setAvailableSeats(req.totalSeats());
        e.setBannerUrl(req.bannerUrl());
        e.setOrganizerId(organizer.getId());
        e.setOrganizerName(req.organizerName() != null && !req.organizerName().isBlank() ? req.organizerName().trim() : organizer.getFullName());
        e.setAssignedSeating(req.assignedSeating());
        e.setFeatured(req.featured());
        e.setStatus(EventStatus.DRAFT);

        return toResponse(eventRepository.save(e));
    }

    @Transactional
    public EventDtos.EventResponse update(Long id, EventDtos.UpdateEventRequest req, AuthenticatedUser actor) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Event not found"));
        enforceOwnershipOrAdmin(event, actor);

        if (event.getStatus() == EventStatus.CANCELLED || event.getStatus() == EventStatus.COMPLETED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "EVENT_LOCKED", "Cannot modify cancelled or completed event");
        }
        event.setTitle(req.title().trim());
        event.setDescription(req.description().trim());
        event.setCategory(req.category().trim());
        event.setVenueName(req.venueName().trim());
        event.setCity(req.city().trim());
        event.setState(req.state().trim());
        event.setEventDate(req.eventDate());
        event.setStartTime(req.startTime());
        event.setEndTime(req.endTime());
        event.setTicketPrice(req.ticketPrice());
        event.setBannerUrl(req.bannerUrl());
        event.setFeatured(req.featured());
        return toResponse(eventRepository.save(event));
    }

    @Transactional
    public EventDtos.EventResponse publish(Long id, AuthenticatedUser actor) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Event not found"));
        enforceOwnershipOrAdmin(event, actor);
        event.setStatus(EventStatus.PUBLISHED);
        return toResponse(eventRepository.save(event));
    }

    @Transactional
    public EventDtos.EventResponse addSeats(Long id, int additionalSeats, AuthenticatedUser actor) {
        Event event = eventRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Event not found"));
        enforceOwnershipOrAdmin(event, actor);
        if (additionalSeats <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SEAT_COUNT", "Additional seats must be positive");
        }
        event.setTotalSeats(event.getTotalSeats() + additionalSeats);
        event.setAvailableSeats(event.getAvailableSeats() + additionalSeats);
        if (event.getStatus() == EventStatus.SOLD_OUT && event.getAvailableSeats() > 0) {
            event.setStatus(EventStatus.PUBLISHED);
        }
        return toResponse(eventRepository.save(event));
    }

    @Transactional
    public void cancelEvent(Long id, AuthenticatedUser actor) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Event not found"));
        enforceOwnershipOrAdmin(event, actor);
        event.setStatus(EventStatus.CANCELLED);
        eventRepository.save(event);
    }

    @Transactional(readOnly = true)
    public Page<EventDtos.EventResponse> listManagedEvents(AuthenticatedUser actor, Pageable pageable) {
        boolean isAdmin = actor.authorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN"));
        if (isAdmin) {
            return eventRepository.findAll(pageable).map(this::toResponse);
        }
        return eventRepository.findByOrganizerId(actor.userId(), pageable).map(this::toResponse);
    }

    private void enforceOwnershipOrAdmin(Event event, AuthenticatedUser actor) {
        boolean isAdmin = actor.authorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN"));
        if (!isAdmin && !event.getOrganizerId().equals(actor.userId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You do not own this event");
        }
    }

    public EventDtos.EventResponse toResponse(Event e) {
        return new EventDtos.EventResponse(
                e.getId(), e.getEventCode(), e.getTitle(), e.getDescription(), e.getCategory(),
                e.getVenueId(), e.getVenueName(), e.getCity(), e.getState(), e.getCountry(),
                e.getEventDate(), e.getStartTime(), e.getEndTime(), e.getTicketPrice(),
                e.getTotalSeats(), e.getAvailableSeats(), e.getBannerUrl(), e.getOrganizerId(),
                e.getOrganizerName(), e.isAssignedSeating(), e.getStatus(), e.isFeatured(),
                e.getViewCount(), e.getCreatedAt(), e.getUpdatedAt()
        );
    }
}
