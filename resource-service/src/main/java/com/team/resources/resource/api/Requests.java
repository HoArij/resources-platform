package com.team.resources.resource.api;

import com.team.resources.resource.domain.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.List;

public final class Requests {
    private Requests() {}

    public record ResourceRequest(
            @NotBlank String name,
            @NotNull ResourceType type,
            @PositiveOrZero double unitCost,
            @Positive Double capacityHoursPerDay,
            List<@Valid Skill> skills,
            String location,
            String state) {}

    public record AvailabilityRequest(
            @NotNull LocalDate startDate,
            @NotNull LocalDate endDate,
            @NotNull AvailabilityType type) {}

    public record ReservationRequest(
            @NotBlank String taskId,
            @NotNull LocalDate startDate,
            @NotNull LocalDate endDate) {}
}
