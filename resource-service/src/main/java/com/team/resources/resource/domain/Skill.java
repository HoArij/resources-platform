package com.team.resources.resource.domain;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record Skill(@NotBlank String name, @NotNull SkillLevel level) {}
