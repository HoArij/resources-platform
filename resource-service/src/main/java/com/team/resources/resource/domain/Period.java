package com.team.resources.resource.domain;

import com.team.resources.common.exception.BusinessException;
import java.time.LocalDate;

public record Period(LocalDate from, LocalDate to) {
    public Period {
        if (from == null || to == null || to.isBefore(from)) {
            throw new BusinessException("INVALID_PERIOD", "La date de fin doit être >= la date de début");
        }
    }

    /** Bornes incluses. */
    public boolean overlaps(Period other) {
        return !from.isAfter(other.to) && !other.from.isAfter(to);
    }
}
