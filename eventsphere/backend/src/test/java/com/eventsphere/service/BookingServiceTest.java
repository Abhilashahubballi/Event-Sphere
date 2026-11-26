package com.eventsphere.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.eventsphere.domain.*;
import com.eventsphere.dto.Dtos.*;
import com.eventsphere.payment.PaymentGateway;
import com.eventsphere.repo.*;
import com.eventsphere.security.AuthUser;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class BookingServiceTest {
    BookingRepository bookings = mock(BookingRepository.class);
    TicketRepository tickets = mock(TicketRepository.class);
    TicketTierRepository tiers = mock(TicketTierRepository.class);
    UserRepository users = mock(UserRepository.class);
    PaymentGateway payments = mock(PaymentGateway.class);
    BookingService service = new BookingService(bookings, tickets, tiers, users, payments);
    AuthUser buyer = new AuthUser(7L, "b@x.com", Role.ATTENDEE);
    TicketTier tier;

    @BeforeEach
    void setup() {
        User org = new User(); org.setId(1L); org.setName("Org");
        Event e = new Event(); e.setId(10L); e.setOrganizer(org); e.setTitle("Show"); e.setVenue("Hall");
        e.setStatus(EventStatus.PUBLISHED);
        e.setStartsAt(Instant.now().plus(10, ChronoUnit.DAYS)); e.setEndsAt(Instant.now().plus(11, ChronoUnit.DAYS));
        tier = new TicketTier(); tier.setId(5L); tier.setEvent(e); tier.setName("GA");
        tier.setPriceCents(50000); tier.setCurrency("INR"); tier.setCapacity(3); tier.setSold(1);
        when(tiers.findByIdForUpdate(5L)).thenReturn(Optional.of(tier));
        when(bookings.findByUserIdAndIdempotencyKey(any(), any())).thenReturn(Optional.empty());
        when(bookings.save(any())).thenAnswer(i -> i.getArgument(0));
        when(tickets.save(any())).thenAnswer(i -> i.getArgument(0));
        when(users.getReferenceById(7L)).thenReturn(new User());
        when(payments.charge(anyInt(), any(), any())).thenReturn(new PaymentGateway.Result(true, "ref", "ok"));
    }

    @Test
    void booksTicketsAndDecrementsInventory() {
        BookingDto dto = service.book(buyer, new BookingRequest(5L, 2, "k1"));
        assertEquals(2, dto.tickets().size());
        assertEquals(100000, dto.totalCents());
        assertEquals(3, tier.getSold());
        assertEquals(0, tier.remaining());
    }

    @Test
    void rejectsWhenNotEnoughInventory() {
        ApiException ex = assertThrows(ApiException.class, () -> service.book(buyer, new BookingRequest(5L, 3, "k2")));
        assertEquals(HttpStatus.CONFLICT, ex.status());
        verify(payments, never()).charge(anyInt(), any(), any());
        assertEquals(1, tier.getSold());
    }

    @Test
    void doesNotKeepInventoryWhenPaymentFails() {
        when(payments.charge(anyInt(), any(), any())).thenReturn(new PaymentGateway.Result(false, null, "declined"));
        assertThrows(ApiException.class, () -> service.book(buyer, new BookingRequest(5L, 1, "k3")));
        assertEquals(1, tier.getSold());
    }
}
