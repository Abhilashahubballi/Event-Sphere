package com.eventsphere.repo;

import com.eventsphere.domain.TicketTier;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TicketTierRepository extends JpaRepository<TicketTier, Long> {

    /** Row-level lock: serialises concurrent purchases of the same tier so inventory can't be oversold. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from TicketTier t where t.id = :id")
    Optional<TicketTier> findByIdForUpdate(@Param("id") Long id);

    List<TicketTier> findByEventIdOrderByPriceCentsAsc(Long eventId);

    @Query("select t from TicketTier t where t.event.id in :ids order by t.priceCents asc")
    List<TicketTier> findByEventIds(@Param("ids") Collection<Long> ids);
}
