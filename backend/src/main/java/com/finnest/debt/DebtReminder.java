package com.finnest.debt;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record DebtReminder(
        UUID debtId,
        String name,
        DebtDirection direction,
        LocalDate date,
        long daysUntil,
        BigDecimal amount,
        String currency,
        boolean overdue) {
}
