package com.eventsphere.dto;

import com.eventsphere.domain.BookingStatus;
import com.eventsphere.domain.EventStatus;
import com.eventsphere.domain.Role;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public final class Dtos {
    private Dtos() {}

    public record RegisterRequest(@NotBlank @Size(max = 100) String name,
                                  @NotBlank @Email @Size(max = 190) String email,
                                  @NotBlank @Size(min = 8, max = 72) String password,
                                  Role role) {}
    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}
    public record UserDto(Long id, String name, String email, Role role) {}
    public record AuthResponse(String token, UserDto user) {}

    public record TierRequest(@NotBlank @Size(max = 100) String name, @Min(0) int priceCents, @Min(1) int capacity) {}
    public record EventRequest(@NotBlank @Size(max = 200) String title, @Size(max = 4000) String description,
                               @NotBlank @Size(max = 200) String venue, @NotBlank @Size(max = 100) String city,
                               @NotBlank @Size(max = 50) String category,
                               @NotNull Instant startsAt, @NotNull Instant endsAt,
                               @NotEmpty @Valid List<TierRequest> tiers) {}
    public record EventUpdate(@NotBlank @Size(max = 200) String title, @Size(max = 4000) String description,
                              @NotBlank @Size(max = 200) String venue, @NotBlank @Size(max = 100) String city,
                              @NotBlank @Size(max = 50) String category,
                              @NotNull Instant startsAt, @NotNull Instant endsAt) {}
    public record TierDto(Long id, String name, int priceCents, String currency, int capacity, int remaining) {}
    public record EventDto(Long id, String title, String description, String venue, String city, String category,
                           Instant startsAt, Instant endsAt, EventStatus status,
                           Long organizerId, String organizerName, List<TierDto> tiers) {}
    public record EventStats(Long eventId, int capacity, int sold, long revenueCents, long checkedIn) {}

    public record BookingRequest(@NotNull Long tierId, @Min(1) @Max(10) int quantity,
                                 @NotBlank @Size(max = 100) String idempotencyKey) {}
    public record TicketDto(Long id, String code, boolean checkedIn) {}
    public record BookingDto(Long id, Long eventId, String eventTitle, Instant eventStartsAt, String venue,
                             String tierName, int quantity, int totalCents, String currency,
                             BookingStatus status, Instant createdAt, List<TicketDto> tickets) {}
    public record CheckInRequest(@NotBlank String code) {}
    public record CheckInResponse(String eventTitle, String tierName, String holder, Instant checkedInAt) {}
}
