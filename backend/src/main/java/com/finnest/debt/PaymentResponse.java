package com.finnest.debt;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record PaymentResponse(UUID id, BigDecimal amount, LocalDate paidOn, String note) {

    public static PaymentResponse from(DebtPayment p) {
        return new PaymentResponse(p.getId(), p.getAmount(), p.getPaidOn(), p.getNote());
    }
}
