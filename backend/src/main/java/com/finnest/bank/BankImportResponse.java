package com.finnest.bank;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record BankImportResponse(
        UUID id,
        String filename,
        String bank,
        int totalRows,
        int imported,
        int duplicatesSkipped,
        int errorCount,
        List<String> errors,
        Instant createdAt,
        UUID accountId,
        LocalDate periodStart,
        LocalDate periodEnd) {

    public static BankImportResponse from(BankImport i, List<String> errors) {
        return new BankImportResponse(
                i.getId(),
                i.getFilename(),
                i.getBank(),
                i.getTotalRows(),
                i.getImportedCount(),
                i.getDuplicateCount(),
                i.getErrorCount(),
                errors,
                i.getCreatedAt(),
                i.getAccountId(),
                i.getPeriodStart(),
                i.getPeriodEnd());
    }
}
