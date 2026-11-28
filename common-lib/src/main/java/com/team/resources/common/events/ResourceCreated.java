package com.team.resources.common.events;

import java.time.Instant;

public record ResourceCreated(
        String eventId, Instant occurredAt,
        String resourceId, String name, String resourceType,
        double unitCost, double capacityHoursPerDay
) implements DomainEvent {}