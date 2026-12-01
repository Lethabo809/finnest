package com.finnest.bank;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "bank_transactions")
public class BankTransaction {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "import_id", nullable = false)
    private UUID importId;

    @Column(name = "tx_date", nullable = false)
    private LocalDate txDate;

    @Column(name = "description", nullable = false, length = 500)
    private String description;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "balance", precision = 12, scale = 2)
    private BigDecimal balance;

    @Column(name = "dedupe_hash", nullable = false, length = 64)
    private String dedupeHash;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected BankTransaction() {
    }

    public BankTransaction(UUID userId, UUID importId, LocalDate txDate, String description,
                           BigDecimal amount, BigDecimal balance, String dedupeHash) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.importId = importId;
        this.txDate = txDate;
        this.description = description;
        this.amount = amount;
        this.balance = balance;
        this.dedupeHash = dedupeHash;
        this.currency = "ZAR";
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getImportId() {
        return importId;
    }

    public LocalDate getTxDate() {
        return txDate;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public String getDedupeHash() {
        return dedupeHash;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
