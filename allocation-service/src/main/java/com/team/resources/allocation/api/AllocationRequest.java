package com.team.resources.allocation.api;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

public record AllocationRequest(
        @NotBlank String resourceId,
        @NotBlank String taskId,
        @NotBlank String projectId,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        @Positive @Max(100) double percentage,
        List<String> requiredSkills,
        boolean explicitValidation) {}