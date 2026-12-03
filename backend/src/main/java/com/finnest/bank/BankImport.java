package com.finnest.bank;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "bank_imports")
public class BankImport {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "filename", nullable = false)
    private String filename;

    @Column(name = "bank", length = 50)
    private String bank;

    @Column(name = "total_rows", nullable = false)
    private int totalRows;

    @Column(name = "imported_count", nullable = false)
    private int importedCount;

    @Column(name = "duplicate_count", nullable = false)
    private int duplicateCount;

    @Column(name = "error_count", nullable = false)
    private int errorCount;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "account_id")
    private UUID accountId;

    @Column(name = "period_start")
    private LocalDate periodStart;

    @Column(name = "period_end")
    private LocalDate periodEnd;

    protected BankImport() {
    }

    public BankImport(UUID userId, String filename, String bank, int totalRows,
                      int importedCount, int duplicateCount, int errorCount) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.filename = filename;
        this.bank = bank;
        this.totalRows = totalRows;
        this.importedCount = importedCount;
        this.duplicateCount = duplicateCount;
        this.errorCount = errorCount;
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getFilename() {
        return filename;
    }

    public String getBank() {
        return bank;
    }

    public int getTotalRows() {
        return totalRows;
    }

    public int getImportedCount() {
        return importedCount;
    }

    public int getDuplicateCount() {
        return duplicateCount;
    }

    public int getErrorCount() {
        return errorCount;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCoverage(UUID accountId, LocalDate periodStart, LocalDate periodEnd) {
        this.accountId = accountId;
        this.periodStart = periodStart;
        this.periodEnd = periodEnd;
    }

    public UUID getAccountId() {
        return accountId;
    }

    public LocalDate getPeriodStart() {
        return periodStart;
    }

    public LocalDate getPeriodEnd() {
        return periodEnd;
    }
}
