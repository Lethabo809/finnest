package com.finnest.bank;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class StatementCoverage {

    static final int SLACK_DAYS = 5;

    public record Result(LocalDate windowStart, LocalDate windowEnd, List<ImportPeriod> missing) {

        public boolean isCovered() {
            return missing.isEmpty();
        }
    }

    private StatementCoverage() {
    }

    public static ImportPeriod window(LocalDate today) {
        return window(today, 3);
    }

    public static ImportPeriod window(LocalDate today, int months) {
        LocalDate firstOfThisMonth = today.withDayOfMonth(1);
        return new ImportPeriod(firstOfThisMonth.minusMonths(months), firstOfThisMonth.minusDays(1));
    }

    public static Result check(LocalDate today, List<ImportPeriod> periods) {
        return check(today, periods, false);
    }

    public static Result check(LocalDate today, List<ImportPeriod> periods, boolean shortHistory) {
        ImportPeriod w = window(today, shortHistory ? 1 : 3);
        List<ImportPeriod> sorted = new ArrayList<>();
        for (ImportPeriod p : periods) {
            if (p.start() != null && p.end() != null) {
                sorted.add(p);
            }
        }
        sorted.sort(Comparator.comparing(ImportPeriod::start));

        List<ImportPeriod> missing = new ArrayList<>();
        LocalDate cursor = w.start();
        for (ImportPeriod p : sorted) {
            if (p.end().isBefore(cursor)) {
                continue;
            }
            if (p.start().isAfter(w.end())) {
                break;
            }
            long gap = ChronoUnit.DAYS.between(cursor, p.start());
            if (gap > SLACK_DAYS) {
                missing.add(new ImportPeriod(cursor, p.start().minusDays(1)));
            }
            cursor = p.end().plusDays(1);
        }
        if (!cursor.isAfter(w.end())) {
            long remaining = ChronoUnit.DAYS.between(cursor, w.end()) + 1;
            if (remaining > SLACK_DAYS) {
                missing.add(new ImportPeriod(cursor, w.end()));
            }
        }
        return new Result(w.start(), w.end(), missing);
    }
}
