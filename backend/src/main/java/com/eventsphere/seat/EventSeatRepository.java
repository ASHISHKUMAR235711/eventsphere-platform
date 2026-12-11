package com.eventsphere.seat;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface EventSeatRepository extends JpaRepository<EventSeat, Long> {
    List<EventSeat> findByEventIdOrderBySectionNameAscSeatLabelAsc(Long eventId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT es FROM EventSeat es WHERE es.eventId = :eventId AND es.id IN :seatIds")
    List<EventSeat> findAllByEventIdAndIdInForUpdate(Long eventId, List<Long> seatIds);
}
