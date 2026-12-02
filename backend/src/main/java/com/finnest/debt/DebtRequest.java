package com.finnest.debt;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record DebtRequest(
        @NotNull DebtDirection direction,
        @NotBlank @Size(max = 255) String counterparty,
        @Size(max = 500) String note,
        @NotNull @Positive BigDecimal amount,
        @Pattern(regexp = "[A-Z]{3}") String currency,
        LocalDate dueDate) {
}
