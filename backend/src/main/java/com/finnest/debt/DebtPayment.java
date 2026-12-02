package com.finnest.debt;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "debt_payments")
public class DebtPayment {

    @Id
    private UUID id;

    @Column(name = "debt_id", nullable = false)
    private UUID debtId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "paid_on", nullable = false)
    private LocalDate paidOn;

    @Column(name = "note", length = 255)
    private String note;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected DebtPayment() {
    }

    public DebtPayment(UUID debtId, UUID userId, BigDecimal amount, LocalDate paidOn, String note) {
        this.id = UUID.randomUUID();
        this.debtId = debtId;
        this.userId = userId;
        this.amount = amount;
        this.paidOn = paidOn;
        this.note = note == null || note.isBlank() ? null : note.trim();
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getDebtId() {
        return debtId;
    }

    public UUID getUserId() {
        return userId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDate getPaidOn() {
        return paidOn;
    }

    public String getNote() {
        return note;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
