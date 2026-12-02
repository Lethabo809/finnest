package com.finnest.debt;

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
@Table(name = "debts")
public class Debt {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "direction", nullable = false, length = 15)
    private DebtDirection direction;

    @Column(name = "counterparty", nullable = false)
    private String counterparty;

    @Column(name = "note", length = 500)
    private String note;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 10)
    private DebtStatus status;

    @Column(name = "settled_on")
    private LocalDate settledOn;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Debt() {
    }

    public Debt(UUID userId) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.status = DebtStatus.OPEN;
        this.currency = "ZAR";
        this.createdAt = Instant.now();
    }

    private static String clean(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    public void apply(DebtDirection direction, String counterparty, String note, BigDecimal amount,
                      String currency, LocalDate dueDate) {
        this.direction = direction;
        this.counterparty = counterparty.trim();
        this.note = clean(note);
        this.amount = amount;
        if (currency != null) {
            this.currency = currency;
        }
        this.dueDate = dueDate;
    }

    public void settle(LocalDate on) {
        this.status = DebtStatus.SETTLED;
        this.settledOn = on;
    }

    public void reopen() {
        this.status = DebtStatus.OPEN;
        this.settledOn = null;
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public DebtDirection getDirection() {
        return direction;
    }

    public String getCounterparty() {
        return counterparty;
    }

    public String getNote() {
        return note;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public DebtStatus getStatus() {
        return status;
    }

    public LocalDate getSettledOn() {
        return settledOn;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
