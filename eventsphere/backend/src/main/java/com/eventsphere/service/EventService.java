package com.eventsphere.service;

import com.eventsphere.domain.*;
import com.eventsphere.dto.Dtos.*;
import com.eventsphere.repo.*;
import com.eventsphere.security.AuthUser;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EventService {
    private final EventRepository events;
    private final TicketTierRepository tiers;
    private final UserRepository users;
    private final BookingRepository bookings;
    private final TicketRepository tickets;
    private final String currency;

    public EventService(EventRepository events, TicketTierRepository tiers, UserRepository users,
                        BookingRepository bookings, TicketRepository tickets, @Value("${app.currency}") String currency) {
        this.events = events; this.tiers = tiers; this.users = users;
        this.bookings = bookings; this.tickets = tickets; this.currency = currency;
    }

    @Transactional(readOnly = true)
    public Page<EventDto> search(String q, String city, String category, int page, int size) {
        Page<Event> p = events.search(EventStatus.PUBLISHED, Instant.now(), nz(q), nz(city), nz(category),
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)));
        Map<Long, List<TicketTier>> byEvent = p.isEmpty() ? Map.of()
                : tiers.findByEventIds(p.getContent().stream().map(Event::getId).toList())
                       .stream().collect(Collectors.groupingBy(t -> t.getEvent().getId()));
        return p.map(e -> toDto(e, byEvent.getOrDefault(e.getId(), List.of())));
    }

    @Transactional(readOnly = true)
    public EventDto get(Long id, AuthUser viewer) {
        Event e = find(id);
        if (e.getStatus() == EventStatus.DRAFT && !canManage(viewer, e)) throw notFound();
        return toDto(e, tiers.findByEventIdOrderByPriceCentsAsc(id));
    }

    @Transactional(readOnly = true)
    public List<EventDto> mine(AuthUser au) {
        return events.findByOrganizerIdOrderByStartsAtDesc(au.id()).stream()
                .map(e -> toDto(e, tiers.findByEventIdOrderByPriceCentsAsc(e.getId()))).toList();
    }

    @Transactional
    public EventDto create(AuthUser au, EventRequest r) {
        validateDates(r.startsAt(), r.endsAt());
        Event e = new Event();
        e.setOrganizer(users.getReferenceById(au.id()));
        apply(e, r.title(), r.description(), r.venue(), r.city(), r.category(), r.startsAt(), r.endsAt());
        events.save(e);
        List<TicketTier> saved = new ArrayList<>();
        for (TierRequest t : r.tiers()) {
            TicketTier tt = new TicketTier();
            tt.setEvent(e); tt.setName(t.name().trim()); tt.setPriceCents(t.priceCents());
            tt.setCapacity(t.capacity()); tt.setCurrency(currency);
            saved.add(tiers.save(tt));
        }
        return toDto(e, saved);
    }

    @Transactional
    public EventDto update(AuthUser au, Long id, EventUpdate r) {
        Event e = owned(au, id);
        validateDates(r.startsAt(), r.endsAt());
        apply(e, r.title(), r.description(), r.venue(), r.city(), r.category(), r.startsAt(), r.endsAt());
        return toDto(e, tiers.findByEventIdOrderByPriceCentsAsc(id));
    }

    @Transactional
    public EventDto publish(AuthUser au, Long id) {
        Event e = owned(au, id);
        if (e.getStatus() == EventStatus.CANCELLED) throw new ApiException(HttpStatus.CONFLICT, "Cancelled events can't be published.");
        e.setStatus(EventStatus.PUBLISHED);
        return toDto(e, tiers.findByEventIdOrderByPriceCentsAsc(id));
    }

    @Transactional(readOnly = true)
    public EventStats stats(AuthUser au, Long id) {
        owned(au, id);
        List<TicketTier> ts = tiers.findByEventIdOrderByPriceCentsAsc(id);
        return new EventStats(id, ts.stream().mapToInt(TicketTier::getCapacity).sum(),
                ts.stream().mapToInt(TicketTier::getSold).sum(), bookings.revenueCents(id), tickets.countCheckedIn(id));
    }

    // ---- helpers ----
    private Event find(Long id) { return events.findById(id).orElseThrow(EventService::notFound); }
    private static ApiException notFound() { return new ApiException(HttpStatus.NOT_FOUND, "Event not found."); }
    private static boolean canManage(AuthUser u, Event e) { return u != null && (u.isAdmin() || e.getOrganizer().getId().equals(u.id())); }
    private Event owned(AuthUser au, Long id) {
        Event e = find(id);
        if (!canManage(au, e)) throw new ApiException(HttpStatus.FORBIDDEN, "You can only manage your own events.");
        return e;
    }
    private static void validateDates(Instant s, Instant e) {
        if (!e.isAfter(s)) throw new ApiException(HttpStatus.BAD_REQUEST, "The event must end after it starts.");
        if (!e.isAfter(Instant.now())) throw new ApiException(HttpStatus.BAD_REQUEST, "The event can't end in the past.");
    }
    private static void apply(Event e, String title, String desc, String venue, String city, String cat, Instant s, Instant en) {
        e.setTitle(title.trim()); e.setDescription(desc); e.setVenue(venue.trim()); e.setCity(city.trim());
        e.setCategory(cat.trim()); e.setStartsAt(s); e.setEndsAt(en);
    }
    private static String nz(String s) { return s == null ? "" : s.trim(); }

    private EventDto toDto(Event e, List<TicketTier> ts) {
        return new EventDto(e.getId(), e.getTitle(), e.getDescription(), e.getVenue(), e.getCity(), e.getCategory(),
                e.getStartsAt(), e.getEndsAt(), e.getStatus(), e.getOrganizer().getId(), e.getOrganizer().getName(),
                ts.stream().map(t -> new TierDto(t.getId(), t.getName(), t.getPriceCents(), t.getCurrency(),
                        t.getCapacity(), t.remaining())).toList());
    }
}
