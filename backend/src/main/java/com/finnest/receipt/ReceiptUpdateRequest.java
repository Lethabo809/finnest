package com.finnest.receipt;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record ReceiptUpdateRequest(
        @Size(max = 255) String retailer,
        LocalDate purchaseDate,
        @PositiveOrZero BigDecimal totalAmount,
        @Size(max = 100) String category,
        @Pattern(regexp = "[A-Z]{3}") String currency) {
}
