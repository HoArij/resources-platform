package com.team.resources.common.events;

import java.time.Instant;

public record AllocationReleased(
        String eventId, Instant occurredAt,
        String allocationId, String resourceId, String taskId
) implements DomainEvent {}