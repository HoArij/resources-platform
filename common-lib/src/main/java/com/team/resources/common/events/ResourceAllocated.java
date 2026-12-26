package com.team.resources.common.events;

import java.time.Instant;
import java.time.LocalDate;

public record ResourceAllocated(
        String eventId, Instant occurredAt,
        String allocationId, String resourceId, String taskId, String projectId,
        LocalDate from, LocalDate to, double percentage
) implements DomainEvent {}