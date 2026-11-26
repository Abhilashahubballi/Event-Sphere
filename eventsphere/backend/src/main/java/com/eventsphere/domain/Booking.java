package com.eventsphere.domain;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity @Table(name = "bookings")
@Getter @Setter @NoArgsConstructor
public class Booking {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id") private User user;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "event_id") private Event event;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "tier_id") private TicketTier tier;
    private int quantity;
    private int totalCents;
    private String currency;
    @Enumerated(EnumType.STRING) private BookingStatus status = BookingStatus.CONFIRMED;
    private String paymentRef;
    private String idempotencyKey;
    private Instant createdAt = Instant.now();
}
