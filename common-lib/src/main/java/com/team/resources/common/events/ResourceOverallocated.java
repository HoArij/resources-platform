package com.team.resources.common.events;

import java.time.Instant;
import java.time.LocalDate;

public record ResourceOverallocated(
        String eventId, Instant occurredAt,
        String resourceId, String resourceName,
        double load, double capacity, LocalDate from, LocalDate to
) implements DomainEvent {}