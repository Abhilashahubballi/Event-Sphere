package com.eventsphere.domain;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity @Table(name = "events")
@Getter @Setter @NoArgsConstructor
public class Event {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "organizer_id") private User organizer;
    private String title;
    private String description;
    private String venue;
    private String city;
    private String category;
    private Instant startsAt;
    private Instant endsAt;
    @Enumerated(EnumType.STRING) private EventStatus status = EventStatus.DRAFT;
    private Instant createdAt = Instant.now();
}
