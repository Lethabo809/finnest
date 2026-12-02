package com.finnest.debt;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record DebtResponse(
        UUID id,
        DebtDirection direction,
        String counterparty,
        String note,
        BigDecimal amount,
        String currency,
        LocalDate dueDate,
        DebtStatus status,
        LocalDate settledOn,
        BigDecimal paid,
        BigDecimal remaining,
        boolean overdue,
        List<PaymentResponse> payments) {

    public static DebtResponse from(Debt d, List<DebtPayment> payments, LocalDate today) {
        BigDecimal paid = BigDecimal.ZERO;
        for (DebtPayment p : payments) {
            paid = paid.add(p.getAmount());
        }
        BigDecimal remaining = d.getAmount().subtract(paid).max(BigDecimal.ZERO);
        boolean overdue = d.getStatus() == DebtStatus.OPEN
                && d.getDueDate() != null
                && d.getDueDate().isBefore(today);
        return new DebtResponse(
                d.getId(),
                d.getDirection(),
                d.getCounterparty(),
                d.getNote(),
                d.getAmount(),
                d.getCurrency(),
                d.getDueDate(),
                d.getStatus(),
                d.getSettledOn(),
                paid,
                remaining,
                overdue,
                payments.stream().map(PaymentResponse::from).toList());
    }
}
