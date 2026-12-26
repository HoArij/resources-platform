package com.team.resources.resource.domain;

import java.util.List;

public record Resource(String id, String name, ResourceType type, ResourceStatus status,
                       double unitCost, double capacityHoursPerDay, List<Skill> skills,
                       String location, String state) {}
