package com.eventsphere.repo;

import com.eventsphere.domain.Ticket;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TicketRepository extends JpaRepository<Ticket, Long> {
    List<Ticket> findByBookingIdIn(java.util.Collection<Long> bookingIds);
    List<Ticket> findByBookingId(Long bookingId);
    Optional<Ticket> findByCode(String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Ticket t where t.code = :code")
    Optional<Ticket> findByCodeForUpdate(@Param("code") String code);

    @Query("select count(t) from Ticket t where t.booking.event.id = :eid and t.checkedInAt is not null")
    long countCheckedIn(@Param("eid") Long eventId);
}
