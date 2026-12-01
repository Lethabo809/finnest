package com.finnest.subscription;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record SubscriptionRequest(
        @NotBlank @Size(max = 255) String name,
        @NotNull @PositiveOrZero BigDecimal amount,
        @Pattern(regexp = "[A-Z]{3}") String currency,
        @NotNull BillingCycle billingCycle,
        LocalDate nextRenewalDate,
        boolean trial,
        LocalDate trialEndDate) {
}
