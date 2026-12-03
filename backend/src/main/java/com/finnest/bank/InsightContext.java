package com.finnest.bank;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record InsightContext(UUID userId, LocalDate today, List<Tx> transactions) {

    public record Tx(LocalDate date, String description, BigDecimal amount, String category, String merchant) {
    }

    public YearMonth lastFullMonth() {
        return YearMonth.from(today).minusMonths(1);
    }

    public List<Tx> inMonth(YearMonth m) {
        return transactions.stream().filter(t -> YearMonth.from(t.date()).equals(m)).toList();
    }

    public boolean hasData(YearMonth m) {
        return !inMonth(m).isEmpty();
    }

    public BigDecimal income(YearMonth m) {
        return inMonth(m).stream()
                .filter(t -> t.amount().signum() > 0)
                .map(Tx::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal spending(YearMonth m) {
        return inMonth(m).stream()
                .filter(t -> t.amount().signum() < 0)
                .map(t -> t.amount().abs())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Map<String, BigDecimal> spendingByCategory(YearMonth m) {
        Map<String, BigDecimal> out = new HashMap<>();
        for (Tx t : inMonth(m)) {
            if (t.amount().signum() < 0) {
                out.merge(t.category(), t.amount().abs(), BigDecimal::add);
            }
        }
        return out;
    }
}
