package com.finnest.bank;

import java.time.Instant;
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
        Instant createdAt) {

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
                i.getCreatedAt());
    }
}
