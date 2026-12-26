package com.team.resources.resource.domain;

import java.time.LocalDate;

public record Availability(String id, LocalDate startDate, LocalDate endDate, AvailabilityType type) {}
