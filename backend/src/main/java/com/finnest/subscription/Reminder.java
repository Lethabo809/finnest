package com.finnest.subscription;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record Reminder(
        UUID subscriptionId,
        String name,
        String type,
        LocalDate date,
        long daysUntil,
        BigDecimal amount,
        String currency) {
}
