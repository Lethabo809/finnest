package com.finnest.profile;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;

public record ProfileItemRequest(
        @NotNull @DecimalMin("0") @DecimalMax("100000000") BigDecimal amount,
        @NotNull @Pattern(regexp = "WEEKLY|BIWEEKLY|MONTHLY|ANNUAL") String frequency,
        @Min(1) @Max(31) Integer expectedDay) {
}
