package com.eventsphere.repo;

import com.eventsphere.domain.Booking;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    Optional<Booking> findByUserIdAndIdempotencyKey(Long userId, String key);

    @Query("select b from Booking b join fetch b.event join fetch b.tier where b.user.id = :uid order by b.createdAt desc")
    List<Booking> findMine(@Param("uid") Long userId);

    @Query("select coalesce(sum(b.totalCents), 0) from Booking b where b.event.id = :eid and b.status = com.eventsphere.domain.BookingStatus.CONFIRMED")
    long revenueCents(@Param("eid") Long eventId);
}
