package com.team.resources.allocation.domain;

import java.time.LocalDate;

public record Allocation(String id, String resourceId, String taskId, String projectId,
                         LocalDate startDate, LocalDate endDate, double percentage,
                         String status, boolean validatedOverride) {}