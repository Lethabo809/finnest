package com.finnest.bank;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class AnalyticsService {

    public record Month(String month, BigDecimal income, BigDecimal spending) {
    }

    public record Merchant(String name, BigDecimal total) {
    }

    public record Category(String name, BigDecimal total) {
    }

    public record Analytics(BigDecimal totalIncome, BigDecimal totalSpending,
                            List<Month> months, List<Merchant> topMerchants,
                            List<Category> categories, List<Merchant> otherMerchants) {
    }

    private record Row(LocalDate date, String description, BigDecimal amount) {
    }

    private final JdbcTemplate jdbc;

    public AnalyticsService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    static boolean isTransfer(String description) {
        String d = description == null ? "" : description.toLowerCase();
        return d.contains("transfer") || d.contains("round-up") || d.contains("round up");
    }

    private static String title(String s) {
        StringBuilder sb = new StringBuilder();
        for (String w : s.split(" ")) {
            if (w.isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        return sb.toString();
    }

    private static List<Merchant> topOf(Map<String, BigDecimal> map, int limit) {
        return map.entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue(Comparator.reverseOrder()))
                .limit(limit)
                .map(e -> new Merchant(title(e.getKey()), e.getValue()))
                .toList();
    }

    public Analytics analyse(UUID userId) {
        List<Row> rows = jdbc.query(
                "SELECT tx_date, description, amount FROM bank_transactions WHERE user_id = ?",
                (rs, i) -> new Row(rs.getDate("tx_date").toLocalDate(),
                        rs.getString("description"), rs.getBigDecimal("amount")),
                userId);

        BigDecimal totalIn = BigDecimal.ZERO;
        BigDecimal totalOut = BigDecimal.ZERO;
        Map<YearMonth, BigDecimal[]> byMonth = new TreeMap<>();
        Map<String, BigDecimal> byMerchant = new HashMap<>();
        Map<String, BigDecimal> byCategory = new HashMap<>();
        Map<String, BigDecimal> otherByMerchant = new HashMap<>();

        for (Row r : rows) {
            if (isTransfer(r.description())) {
                continue;
            }
            BigDecimal[] m = byMonth.computeIfAbsent(YearMonth.from(r.date()),
                    k -> new BigDecimal[] {BigDecimal.ZERO, BigDecimal.ZERO});
            if (r.amount().signum() >= 0) {
                m[0] = m[0].add(r.amount());
                totalIn = totalIn.add(r.amount());
            } else {
                BigDecimal spent = r.amount().abs();
                m[1] = m[1].add(spent);
                totalOut = totalOut.add(spent);
                String key = RecurringDetector.normalize(r.description());
                String cat = Categorizer.categorize(r.description());
                byCategory.merge(cat, spent, BigDecimal::add);
                if (!key.isEmpty()) {
                    byMerchant.merge(key, spent, BigDecimal::add);
                    if (Categorizer.OTHER.equals(cat)) {
                        otherByMerchant.merge(key, spent, BigDecimal::add);
                    }
                }
            }
        }

        List<Month> months = new ArrayList<>();
        byMonth.forEach((k, v) -> months.add(new Month(k.toString(), v[0], v[1])));

        List<Category> categories = byCategory.entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue(Comparator.reverseOrder()))
                .map(e -> new Category(e.getKey(), e.getValue()))
                .toList();

        return new Analytics(totalIn, totalOut, months, topOf(byMerchant, 8),
                categories, topOf(otherByMerchant, 15));
    }
}
