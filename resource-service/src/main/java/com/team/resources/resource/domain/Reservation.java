package com.team.resources.resource.domain;

import java.time.LocalDate;

public record Reservation(String id, String equipmentId, String taskId,
                          LocalDate startDate, LocalDate endDate) {}
