package com.team.resources.resource.domain;

import com.team.resources.common.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class PeriodTest {

    private static Period p(int from, int to) {
        return new Period(LocalDate.of(2027, 1, from), LocalDate.of(2027, 1, to));
    }

    @Test
    void detecteLeChevauchement() {
        assertTrue(p(1, 5).overlaps(p(5, 8)));
        assertFalse(p(1, 5).overlaps(p(6, 8)));
    }

    @Test
    void refuseUneFinAvantLeDebut() {
        assertThrows(BusinessException.class, () -> p(5, 1));
    }
}
