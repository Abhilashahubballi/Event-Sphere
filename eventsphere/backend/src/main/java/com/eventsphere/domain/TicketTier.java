package com.eventsphere.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity @Table(name = "ticket_tiers")
@Getter @Setter @NoArgsConstructor
public class TicketTier {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "event_id") private Event event;
    private String name;
    private int priceCents;
    private String currency;
    private int capacity;
    private int sold;

    public int remaining() { return capacity - sold; }
}
