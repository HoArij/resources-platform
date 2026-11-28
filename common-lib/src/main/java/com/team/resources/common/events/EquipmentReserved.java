package com.team.resources.common.events;

import java.time.Instant;
import java.time.LocalDate;

public record EquipmentReserved(
        String eventId, Instant occurredAt,
        String equipmentId, String taskId, LocalDate from, LocalDate to
) implements DomainEvent {}