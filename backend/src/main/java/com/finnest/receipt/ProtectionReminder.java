package com.finnest.receipt;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record ProtectionReminder(
        UUID receiptId,
        String name,
        String type,
        LocalDate date,
        long daysUntil,
        BigDecimal amount,
        String currency) {
}