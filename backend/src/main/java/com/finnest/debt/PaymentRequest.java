package com.finnest.debt;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record PaymentRequest(
        @NotNull @Positive BigDecimal amount,
        LocalDate paidOn,
        @Size(max = 255) String note) {
}
