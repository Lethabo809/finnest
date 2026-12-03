package com.finnest.bank;

import java.time.LocalDate;
import java.util.Collection;

public record ImportPeriod(LocalDate start, LocalDate end) {

    public static ImportPeriod of(Collection<LocalDate> dates) {
        LocalDate min = null;
        LocalDate max = null;
        for (LocalDate d : dates) {
            if (min == null || d.isBefore(min)) {
                min = d;
            }
            if (max == null || d.isAfter(max)) {
                max = d;
            }
        }
        return new ImportPeriod(min, max);
    }
}
