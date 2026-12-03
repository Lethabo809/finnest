package com.finnest.bank;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class InsightService {

    private static final Logger log = LoggerFactory.getLogger(InsightService.class);
    private static final ZoneId ZONE = ZoneId.of("Africa/Johannesburg");

    private final JdbcTemplate jdbc;
    private final List<InsightProvider> providers;

    public InsightService(JdbcTemplate jdbc, List<InsightProvider> providers) {
        this.jdbc = jdbc;
        this.providers = providers;
    }

    public List<Insight> insights(UUID userId) {
        List<InsightContext.Tx> txs = jdbc.query(
                "SELECT tx_date, description, amount FROM bank_transactions WHERE user_id = ?",
                (rs, i) -> {
                    String d = rs.getString("description");
                    return new InsightContext.Tx(rs.getDate("tx_date").toLocalDate(), d,
                            rs.getBigDecimal("amount"), Categorizer.categorize(d), RecurringDetector.normalize(d));
                },
                userId).stream()
                .filter(t -> !AnalyticsService.isTransfer(t.description()))
                .toList();

        InsightContext ctx = new InsightContext(userId, LocalDate.now(ZONE), txs);
        List<Insight> out = new ArrayList<>();
        for (InsightProvider p : providers) {
            try {
                out.addAll(p.build(ctx));
            } catch (RuntimeException e) {
                log.warn("Insight {} failed", p.getClass().getSimpleName(), e);
            }
        }
        out.sort(Comparator.comparingInt(Insight::priority).reversed());
        return out;
    }
}
