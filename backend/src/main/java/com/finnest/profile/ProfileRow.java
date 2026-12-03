package com.finnest.profile;

import java.math.BigDecimal;

public record ProfileRow(
        String key,
        String label,
        boolean custom,
        boolean answered,
        BigDecimal amount,
        String frequency,
        Integer expectedDay) {
}
