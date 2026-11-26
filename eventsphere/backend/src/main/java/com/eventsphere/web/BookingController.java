package com.eventsphere.web;

import com.eventsphere.dto.Dtos.*;
import com.eventsphere.security.AuthUser;
import com.eventsphere.service.BookingService;
import com.eventsphere.service.TicketService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api")
public class BookingController {
    private final BookingService bookings;
    private final TicketService tickets;
    public BookingController(BookingService bookings, TicketService tickets) { this.bookings = bookings; this.tickets = tickets; }

    @PostMapping("/bookings")
    public BookingDto book(@AuthenticationPrincipal AuthUser au, @Valid @RequestBody BookingRequest r) { return bookings.book(au, r); }

    @GetMapping("/bookings/mine")
    public List<BookingDto> mine(@AuthenticationPrincipal AuthUser au) { return bookings.mine(au); }

    @PostMapping("/bookings/{id}/cancel")
    public BookingDto cancel(@AuthenticationPrincipal AuthUser au, @PathVariable Long id) { return bookings.cancel(au, id); }

    @GetMapping(value = "/tickets/{code}/qr", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> qr(@AuthenticationPrincipal AuthUser au, @PathVariable String code) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(tickets.qrPng(au, code));
    }

    @PostMapping("/checkin") @PreAuthorize("hasAnyRole('ORGANIZER','ADMIN')")
    public CheckInResponse checkIn(@AuthenticationPrincipal AuthUser au, @Valid @RequestBody CheckInRequest r) { return tickets.checkIn(au, r.code()); }
}
