package com.finnest.bank;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RecurringPattern(
        String merchant,
        String cycle,
        int occurrences,
        BigDecimal latestAmount,
        LocalDate lastDate,
        LocalDate nextExpected,
        boolean priceChanged,
        BigDecimal previousAmount,
        LocalDate changedOn,
        boolean possibleDuplicate,
        String status) {
}
