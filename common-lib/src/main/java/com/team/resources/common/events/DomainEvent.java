package com.team.resources.common.events;

import java.time.Instant;

public interface DomainEvent {
    String eventId();
    Instant occurredAt();
}