package com.finnest.subscription;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SubscriptionService {

    private static final ZoneId ZONE = ZoneId.of("Africa/Johannesburg");

    private final SubscriptionRepository repo;

    public SubscriptionService(SubscriptionRepository repo) {
        this.repo = repo;
    }

    private static void checkTrial(SubscriptionRequest req) {
        if (req.trial() && req.trialEndDate() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "trialEndDate is required for a trial");
        }
    }

    public Subscription create(UUID userId, SubscriptionRequest req) {
        checkTrial(req);
        Subscription s = new Subscription(userId);
        s.apply(req.name(), req.amount(), req.currency(), req.billingCycle(),
                req.nextRenewalDate(), req.trial(), req.trialEndDate());
        return repo.save(s);
    }

    public List<Subscription> list(UUID userId, SubscriptionStatus status) {
        if (status == null) {
            return repo.findByUserIdOrderByCreatedAtDesc(userId);
        }
        return repo.findByUserIdAndStatusOrderByCreatedAtDesc(userId, status);
    }

    public Subscription get(UUID userId, UUID id) {
        return repo.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Subscription not found"));
    }

    @Transactional
    public Subscription update(UUID userId, UUID id, SubscriptionRequest req) {
        checkTrial(req);
        Subscription s = get(userId, id);
        s.apply(req.name(), req.amount(), req.currency(), req.billingCycle(),
                req.nextRenewalDate(), req.trial(), req.trialEndDate());
        return repo.save(s);
    }

    @Transactional
    public Subscription cancel(UUID userId, UUID id, CancelRequest req) {
        Subscription s = get(userId, id);
        if (s.getStatus() == SubscriptionStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Subscription already cancelled");
        }
        LocalDate on = req != null && req.cancelledOn() != null ? req.cancelledOn() : LocalDate.now(ZONE);
        s.cancel(on, req == null ? null : req.confirmationNumber());
        return repo.save(s);
    }

    @Transactional
    public void delete(UUID userId, UUID id) {
        repo.delete(get(userId, id));
    }

    public List<CurrencyTotal> summary(UUID userId) {
        Map<String, List<Subscription>> byCurrency = repo
                .findByUserIdAndStatusOrderByCreatedAtDesc(userId, SubscriptionStatus.ACTIVE).stream()
                .filter(s -> !s.isTrial())
                .collect(Collectors.groupingBy(Subscription::getCurrency, TreeMap::new, Collectors.toList()));
        List<CurrencyTotal> out = new ArrayList<>();
        for (Map.Entry<String, List<Subscription>> e : byCurrency.entrySet()) {
            BigDecimal annual = BigDecimal.ZERO;
            for (Subscription s : e.getValue()) {
                BigDecimal yearly = s.getBillingCycle() == BillingCycle.MONTHLY
                        ? s.getAmount().multiply(BigDecimal.valueOf(12))
                        : s.getAmount();
                annual = annual.add(yearly);
            }
            BigDecimal monthly = annual.divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);
            out.add(new CurrencyTotal(e.getKey(), monthly, annual.setScale(2, RoundingMode.HALF_UP), e.getValue().size()));
        }
        return out;
    }

    public List<Reminder> reminders(UUID userId, int days) {
        int window = Math.min(Math.max(days, 1), 365);
        LocalDate today = LocalDate.now(ZONE);
        LocalDate end = today.plusDays(window);
        List<Reminder> out = new ArrayList<>();
        for (Subscription s : repo.findByUserIdAndStatusOrderByCreatedAtDesc(userId, SubscriptionStatus.ACTIVE)) {
            if (s.isTrial()) {
                LocalDate d = s.getTrialEndDate();
                if (d != null && !d.isBefore(today) && !d.isAfter(end)) {
                    out.add(new Reminder(s.getId(), s.getName(), "TRIAL_ENDING", d,
                            ChronoUnit.DAYS.between(today, d), s.getAmount(), s.getCurrency()));
                }
            } else {
                LocalDate d = s.getNextRenewalDate();
                if (d != null && !d.isBefore(today) && !d.isAfter(end)) {
                    out.add(new Reminder(s.getId(), s.getName(), "RENEWAL", d,
                            ChronoUnit.DAYS.between(today, d), s.getAmount(), s.getCurrency()));
                }
            }
        }
        out.sort(Comparator.comparing(Reminder::date));
        return out;
    }
}
