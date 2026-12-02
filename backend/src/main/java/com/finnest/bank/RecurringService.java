package com.finnest.bank;

import com.finnest.subscription.BillingCycle;
import com.finnest.subscription.SubscriptionRequest;
import com.finnest.subscription.SubscriptionService;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RecurringService {

    private static final ZoneId ZONE = ZoneId.of("Africa/Johannesburg");

    private final JdbcTemplate jdbc;
    private final SubscriptionService subscriptions;

    public RecurringService(JdbcTemplate jdbc, SubscriptionService subscriptions) {
        this.jdbc = jdbc;
        this.subscriptions = subscriptions;
    }

    private List<RecurringPattern> allPatterns(UUID userId) {
        List<RecurringDetector.Tx> txs = jdbc.query(
                "SELECT tx_date, description, amount FROM bank_transactions WHERE user_id = ? ORDER BY tx_date",
                (rs, i) -> new RecurringDetector.Tx(
                        rs.getDate("tx_date").toLocalDate(),
                        rs.getString("description"),
                        rs.getBigDecimal("amount")),
                userId);
        return RecurringDetector.detect(txs);
    }

    public List<RecurringPattern> detect(UUID userId) {
        Set<String> decided = new HashSet<>(jdbc.queryForList(
                "SELECT merchant_key FROM recurring_decisions WHERE user_id = ?",
                String.class, userId));
        return allPatterns(userId).stream()
                .filter(p -> !decided.contains(RecurringDetector.normalize(p.merchant())))
                .toList();
    }

    private void saveDecision(UUID userId, String key, String decision) {
        jdbc.update(
                "INSERT INTO recurring_decisions (id, user_id, merchant_key, decision) VALUES (?, ?, ?, ?) "
                        + "ON CONFLICT (user_id, merchant_key) DO UPDATE SET decision = EXCLUDED.decision",
                UUID.randomUUID(), userId, key, decision);
    }

    @Transactional
    public void confirm(UUID userId, String merchant) {
        String key = RecurringDetector.normalize(merchant);
        RecurringPattern p = allPatterns(userId).stream()
                .filter(x -> RecurringDetector.normalize(x.merchant()).equals(key))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pattern not found"));

        boolean monthly = "MONTHLY".equals(p.cycle());
        LocalDate next = p.nextExpected();
        LocalDate today = LocalDate.now(ZONE);
        while (next.isBefore(today)) {
            next = monthly ? next.plusMonths(1) : next.plusYears(1);
        }

        subscriptions.create(userId, new SubscriptionRequest(
                p.merchant(), p.latestAmount(), "ZAR",
                monthly ? BillingCycle.MONTHLY : BillingCycle.ANNUAL,
                next, false, null));
        saveDecision(userId, key, "CONFIRMED");
    }

    public void dismiss(UUID userId, String merchant) {
        saveDecision(userId, RecurringDetector.normalize(merchant), "DISMISSED");
    }
}
