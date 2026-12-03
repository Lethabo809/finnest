package com.finnest.bank;

import java.time.Instant;
import java.util.UUID;

public record BankAccountResponse(UUID id, String bankName, String nickname, Instant createdAt) {

    public static BankAccountResponse from(BankAccount a) {
        return new BankAccountResponse(a.getId(), a.getBankName(), a.getNickname(), a.getCreatedAt());
    }
}
