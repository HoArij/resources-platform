package com.team.resources.common.events;

import java.time.Instant;
import java.time.LocalDate;

public record AvailabilityChanged(
        String eventId, Instant occurredAt,
        String resourceId, LocalDate from, LocalDate to, String availabilityType
) implements DomainEvent {}