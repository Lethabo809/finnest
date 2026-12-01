package com.finnest.bank;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record BankTransactionResponse(
        UUID id,
        UUID importId,
        LocalDate date,
        String description,
        BigDecimal amount,
        String currency,
        BigDecimal balance) {

    public static BankTransactionResponse from(BankTransaction t) {
        return new BankTransactionResponse(
                t.getId(),
                t.getImportId(),
                t.getTxDate(),
                t.getDescription(),
                t.getAmount(),
                t.getCurrency(),
                t.getBalance());
    }
}
