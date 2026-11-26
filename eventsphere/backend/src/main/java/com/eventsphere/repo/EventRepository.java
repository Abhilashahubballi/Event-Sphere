package com.eventsphere.repo;

import com.eventsphere.domain.Event;
import com.eventsphere.domain.EventStatus;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EventRepository extends JpaRepository<Event, Long> {

    @Query("""
        select e from Event e
        where e.status = :status and e.endsAt > :now
          and (:q = '' or lower(e.title) like lower(concat('%', :q, '%')))
          and (:city = '' or lower(e.city) = lower(:city))
          and (:category = '' or e.category = :category)
        order by e.startsAt asc
        """)
    Page<Event> search(@Param("status") EventStatus status, @Param("now") Instant now,
                       @Param("q") String q, @Param("city") String city,
                       @Param("category") String category, Pageable pageable);

    List<Event> findByOrganizerIdOrderByStartsAtDesc(Long organizerId);
}
