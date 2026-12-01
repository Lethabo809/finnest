package com.finnest.subscription;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record SubscriptionResponse(
        UUID id,
        String name,
        BigDecimal amount,
        String currency,
        BillingCycle billingCycle,
        LocalDate nextRenewalDate,
        boolean trial,
        LocalDate trialEndDate,
        SubscriptionStatus status,
        LocalDate cancelledOn,
        String cancellationConfirmation,
        Instant createdAt) {

    public static SubscriptionResponse from(Subscription s) {
        return new SubscriptionResponse(
                s.getId(),
                s.getName(),
                s.getAmount(),
                s.getCurrency(),
                s.getBillingCycle(),
                s.getNextRenewalDate(),
                s.isTrial(),
                s.getTrialEndDate(),
                s.getStatus(),
                s.getCancelledOn(),
                s.getCancellationConfirmation(),
                s.getCreatedAt());
    }
}
