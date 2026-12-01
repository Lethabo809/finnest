package com.finnest.subscription;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "subscriptions")
public class Subscription {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(name = "billing_cycle", nullable = false, length = 10)
    private BillingCycle billingCycle;

    @Column(name = "next_renewal_date")
    private LocalDate nextRenewalDate;

    @Column(name = "is_trial", nullable = false)
    private boolean trial;

    @Column(name = "trial_end_date")
    private LocalDate trialEndDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 10)
    private SubscriptionStatus status;

    @Column(name = "cancelled_on")
    private LocalDate cancelledOn;

    @Column(name = "cancellation_confirmation")
    private String cancellationConfirmation;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Subscription() {
    }

    public Subscription(UUID userId) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.currency = "ZAR";
        this.status = SubscriptionStatus.ACTIVE;
        this.createdAt = Instant.now();
    }

    public void apply(String name, BigDecimal amount, String currency, BillingCycle billingCycle,
                      LocalDate nextRenewalDate, boolean trial, LocalDate trialEndDate) {
        this.name = name.trim();
        this.amount = amount;
        if (currency != null) {
            this.currency = currency;
        }
        this.billingCycle = billingCycle;
        this.nextRenewalDate = nextRenewalDate;
        this.trial = trial;
        this.trialEndDate = trial ? trialEndDate : null;
    }

    public void cancel(LocalDate on, String confirmation) {
        this.status = SubscriptionStatus.CANCELLED;
        this.cancelledOn = on;
        this.cancellationConfirmation = confirmation == null || confirmation.isBlank() ? null : confirmation.trim();
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public BillingCycle getBillingCycle() {
        return billingCycle;
    }

    public LocalDate getNextRenewalDate() {
        return nextRenewalDate;
    }

    public boolean isTrial() {
        return trial;
    }

    public LocalDate getTrialEndDate() {
        return trialEndDate;
    }

    public SubscriptionStatus getStatus() {
        return status;
    }

    public LocalDate getCancelledOn() {
        return cancelledOn;
    }

    public String getCancellationConfirmation() {
        return cancellationConfirmation;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
