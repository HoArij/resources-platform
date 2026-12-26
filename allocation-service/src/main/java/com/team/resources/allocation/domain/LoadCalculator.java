package com.team.resources.allocation.domain;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

public final class LoadCalculator {
    private LoadCalculator() {}

    /** Charge maximale (%) sur les jours ouvrés de la période. */
    public static double peak(List<Allocation> active, LocalDate from, LocalDate to, double added) {
        double max = 0;
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            if (d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY) continue;
            LocalDate day = d;
            double load = added + active.stream()
                    .filter(a -> !day.isBefore(a.startDate()) && !day.isAfter(a.endDate()))
                    .mapToDouble(Allocation::percentage).sum();
            max = Math.max(max, load);
        }
        return max;
    }
}