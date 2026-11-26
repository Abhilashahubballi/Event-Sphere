package com.eventsphere.web;

import com.eventsphere.dto.Dtos.*;
import com.eventsphere.security.AuthUser;
import com.eventsphere.service.EventService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api")
public class EventController {
    private final EventService events;
    public EventController(EventService events) { this.events = events; }

    @GetMapping("/events")
    public Page<EventDto> search(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "") String city,
                                 @RequestParam(defaultValue = "") String category,
                                 @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "12") int size) {
        return events.search(q, city, category, page, size);
    }

    @GetMapping("/events/{id}")
    public EventDto get(@PathVariable Long id, @AuthenticationPrincipal AuthUser au) { return events.get(id, au); }

    @GetMapping("/organizer/events") @PreAuthorize("hasAnyRole('ORGANIZER','ADMIN')")
    public List<EventDto> mine(@AuthenticationPrincipal AuthUser au) { return events.mine(au); }

    @PostMapping("/events") @PreAuthorize("hasAnyRole('ORGANIZER','ADMIN')")
    public EventDto create(@AuthenticationPrincipal AuthUser au, @Valid @RequestBody EventRequest r) { return events.create(au, r); }

    @PutMapping("/events/{id}") @PreAuthorize("hasAnyRole('ORGANIZER','ADMIN')")
    public EventDto update(@AuthenticationPrincipal AuthUser au, @PathVariable Long id, @Valid @RequestBody EventUpdate r) { return events.update(au, id, r); }

    @PostMapping("/events/{id}/publish") @PreAuthorize("hasAnyRole('ORGANIZER','ADMIN')")
    public EventDto publish(@AuthenticationPrincipal AuthUser au, @PathVariable Long id) { return events.publish(au, id); }

    @GetMapping("/events/{id}/stats") @PreAuthorize("hasAnyRole('ORGANIZER','ADMIN')")
    public EventStats stats(@AuthenticationPrincipal AuthUser au, @PathVariable Long id) { return events.stats(au, id); }
}
