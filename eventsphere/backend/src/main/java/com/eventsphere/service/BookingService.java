package com.eventsphere.service;

import com.eventsphere.domain.*;
import com.eventsphere.dto.Dtos.*;
import com.eventsphere.payment.PaymentGateway;
import com.eventsphere.repo.*;
import com.eventsphere.security.AuthUser;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingService {
    private static final SecureRandom RNG = new SecureRandom();
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"; // no 0/O/1/I

    private final BookingRepository bookings;
    private final TicketRepository tickets;
    private final TicketTierRepository tiers;
    private final UserRepository users;
    private final PaymentGateway payments;

    public BookingService(BookingRepository bookings, TicketRepository tickets, TicketTierRepository tiers,
                          UserRepository users, PaymentGateway payments) {
        this.bookings = bookings; this.tickets = tickets; this.tiers = tiers; this.users = users; this.payments = payments;
    }

    /**
     * Books tickets. The tier row is locked (SELECT ... FOR UPDATE) for the duration of the transaction so two
     * buyers can never both take the last ticket. The idempotency key makes client retries safe.
     * Trade-off: the lock is held during the payment call; with a real gateway, keep its timeout short
     * or move to a reserve-then-confirm flow if tiers become very hot.
     */
    @Transactional
    public BookingDto book(AuthUser au, BookingRequest req) {
        var existing = bookings.findByUserIdAndIdempotencyKey(au.id(), req.idempotencyKey());
        if (existing.isPresent()) return toDto(existing.get(), tickets.findByBookingId(existing.get().getId()));

        TicketTier tier = tiers.findByIdForUpdate(req.tierId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Ticket tier not found."));
        Event event = tier.getEvent();
        if (event.getStatus() != EventStatus.PUBLISHED || !event.getEndsAt().isAfter(Instant.now()))
            throw new ApiException(HttpStatus.CONFLICT, "This event isn't open for booking.");
        if (tier.remaining() < req.quantity())
            throw new ApiException(HttpStatus.CONFLICT, tier.remaining() == 0
                    ? "This ticket type is sold out." : "Only " + tier.remaining() + " tickets left for this type.");

        int total = Math.multiplyExact(tier.getPriceCents(), req.quantity());
        String ref = null;
        if (total > 0) {
            var result = payments.charge(total, tier.getCurrency(), au.id() + ":" + req.idempotencyKey());
            if (!result.success()) throw new ApiException(HttpStatus.PAYMENT_REQUIRED, "Payment failed: " + result.message());
            ref = result.reference();
        }

        tier.setSold(tier.getSold() + req.quantity());
        Booking b = new Booking();
        b.setUser(users.getReferenceById(au.id())); b.setEvent(event); b.setTier(tier);
        b.setQuantity(req.quantity()); b.setTotalCents(total); b.setCurrency(tier.getCurrency());
        b.setPaymentRef(ref); b.setIdempotencyKey(req.idempotencyKey());
        bookings.save(b);

        List<Ticket> created = new java.util.ArrayList<>();
        for (int i = 0; i < req.quantity(); i++) {
            Ticket t = new Ticket();
            t.setBooking(b); t.setCode(newCode());
            created.add(tickets.save(t));
        }
        return toDto(b, created);
    }

    @Transactional(readOnly = true)
    public List<BookingDto> mine(AuthUser au) {
        List<Booking> list = bookings.findMine(au.id());
        Map<Long, List<Ticket>> byBooking = list.isEmpty() ? Map.of()
                : tickets.findByBookingIdIn(list.stream().map(Booking::getId).toList())
                         .stream().collect(Collectors.groupingBy(t -> t.getBooking().getId()));
        return list.stream().map(b -> toDto(b, byBooking.getOrDefault(b.getId(), List.of()))).toList();
    }

    @Transactional
    public BookingDto cancel(AuthUser au, Long id) {
        Booking b = bookings.findById(id).filter(x -> x.getUser().getId().equals(au.id()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Booking not found."));
        if (b.getStatus() != BookingStatus.CONFIRMED) throw new ApiException(HttpStatus.CONFLICT, "This booking is already cancelled.");
        if (!b.getEvent().getStartsAt().isAfter(Instant.now().plus(Duration.ofHours(24))))
            throw new ApiException(HttpStatus.CONFLICT, "Bookings can only be cancelled up to 24 hours before the event.");
        List<Ticket> ts = tickets.findByBookingId(b.getId());
        if (ts.stream().anyMatch(t -> t.getCheckedInAt() != null))
            throw new ApiException(HttpStatus.CONFLICT, "Tickets that have been used can't be cancelled.");

        TicketTier tier = tiers.findByIdForUpdate(b.getTier().getId()).orElseThrow();
        if (b.getTotalCents() > 0) payments.refund(b.getPaymentRef(), b.getTotalCents());
        tier.setSold(Math.max(0, tier.getSold() - b.getQuantity()));
        b.setStatus(BookingStatus.CANCELLED);
        return toDto(b, ts);
    }

    private static String newCode() {
        StringBuilder sb = new StringBuilder("ES-");
        for (int i = 0; i < 12; i++) sb.append(ALPHABET.charAt(RNG.nextInt(ALPHABET.length())));
        return sb.toString();
    }

    private BookingDto toDto(Booking b, List<Ticket> ts) {
        return new BookingDto(b.getId(), b.getEvent().getId(), b.getEvent().getTitle(), b.getEvent().getStartsAt(),
                b.getEvent().getVenue(), b.getTier().getName(), b.getQuantity(), b.getTotalCents(), b.getCurrency(),
                b.getStatus(), b.getCreatedAt(),
                ts.stream().map(t -> new TicketDto(t.getId(), t.getCode(), t.getCheckedInAt() != null)).toList());
    }
}
