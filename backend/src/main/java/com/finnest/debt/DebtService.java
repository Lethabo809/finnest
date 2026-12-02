package com.finnest.debt;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DebtService {

    private static final ZoneId ZONE = ZoneId.of("Africa/Johannesburg");

    private final DebtRepository debts;
    private final DebtPaymentRepository payments;

    public DebtService(DebtRepository debts, DebtPaymentRepository payments) {
        this.debts = debts;
        this.payments = payments;
    }

    private Debt find(UUID userId, UUID id) {
        return debts.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Debt not found"));
    }

    private List<DebtPayment> paymentsOf(UUID userId, UUID debtId) {
        return payments.findByDebtIdAndUserIdOrderByPaidOnDescCreatedAtDesc(debtId, userId);
    }

    private static BigDecimal sum(List<DebtPayment> list) {
        BigDecimal total = BigDecimal.ZERO;
        for (DebtPayment p : list) {
            total = total.add(p.getAmount());
        }
        return total;
    }

    private DebtResponse view(UUID userId, Debt d) {
        return DebtResponse.from(d, paymentsOf(userId, d.getId()), LocalDate.now(ZONE));
    }

    public List<DebtResponse> list(UUID userId) {
        LocalDate today = LocalDate.now(ZONE);
        Map<UUID, List<DebtPayment>> byDebt = payments.findByUserId(userId).stream()
                .sorted(Comparator.comparing(DebtPayment::getPaidOn).thenComparing(DebtPayment::getCreatedAt).reversed())
                .collect(Collectors.groupingBy(DebtPayment::getDebtId));
        return debts.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(d -> DebtResponse.from(d, byDebt.getOrDefault(d.getId(), List.of()), today))
                .toList();
    }

    @Transactional
    public DebtResponse create(UUID userId, DebtRequest req) {
        Debt d = new Debt(userId);
        d.apply(req.direction(), req.counterparty(), req.note(), req.amount(), req.currency(), req.dueDate());
        return view(userId, debts.save(d));
    }

    @Transactional
    public DebtResponse update(UUID userId, UUID id, DebtRequest req) {
        Debt d = find(userId, id);
        BigDecimal paid = sum(paymentsOf(userId, id));
        if (req.amount().compareTo(paid) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Amount cannot be less than what is already paid");
        }
        d.apply(req.direction(), req.counterparty(), req.note(), req.amount(), req.currency(), req.dueDate());
        if (req.amount().compareTo(paid) == 0) {
            d.settle(LocalDate.now(ZONE));
        } else if (d.getStatus() == DebtStatus.SETTLED) {
            d.reopen();
        }
        return view(userId, debts.save(d));
    }

    @Transactional
    public DebtResponse addPayment(UUID userId, UUID id, PaymentRequest req) {
        Debt d = find(userId, id);
        if (d.getStatus() == DebtStatus.SETTLED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This debt is already settled");
        }
        BigDecimal remaining = d.getAmount().subtract(sum(paymentsOf(userId, id)));
        if (req.amount().compareTo(remaining) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment is more than what is still outstanding");
        }
        LocalDate on = req.paidOn() != null ? req.paidOn() : LocalDate.now(ZONE);
        payments.save(new DebtPayment(id, userId, req.amount(), on, req.note()));
        if (req.amount().compareTo(remaining) == 0) {
            d.settle(on);
            debts.save(d);
        }
        return view(userId, d);
    }

    @Transactional
    public DebtResponse deletePayment(UUID userId, UUID id, UUID paymentId) {
        Debt d = find(userId, id);
        DebtPayment p = payments.findByIdAndUserId(paymentId, userId)
                .filter(x -> x.getDebtId().equals(id))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
        BigDecimal paidBefore = sum(paymentsOf(userId, id));
        payments.delete(p);
        BigDecimal remaining = d.getAmount().subtract(paidBefore.subtract(p.getAmount()));
        if (d.getStatus() == DebtStatus.SETTLED && remaining.signum() > 0) {
            d.reopen();
            debts.save(d);
        }
        return view(userId, d);
    }

    @Transactional
    public DebtResponse settle(UUID userId, UUID id) {
        Debt d = find(userId, id);
        d.settle(LocalDate.now(ZONE));
        return view(userId, debts.save(d));
    }

    @Transactional
    public DebtResponse reopen(UUID userId, UUID id) {
        Debt d = find(userId, id);
        d.reopen();
        return view(userId, debts.save(d));
    }

    @Transactional
    public void delete(UUID userId, UUID id) {
        debts.delete(find(userId, id));
    }
}
