package com.finnest.debt;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class DebtReminderService {

    private static final ZoneId ZONE = ZoneId.of("Africa/Johannesburg");

    private final JdbcTemplate jdbc;

    public DebtReminderService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<DebtReminder> upcoming(UUID userId, int days) {
        int window = Math.min(Math.max(days, 1), 365);
        LocalDate today = LocalDate.now(ZONE);
        LocalDate end = today.plusDays(window);
        List<DebtReminder> rows = jdbc.query(
                "SELECT d.id, d.counterparty, d.direction, d.due_date, d.currency, "
                        + "d.amount - COALESCE((SELECT SUM(p.amount) FROM debt_payments p WHERE p.debt_id = d.id), 0) AS remaining "
                        + "FROM debts d WHERE d.user_id = ? AND d.status = 'OPEN' "
                        + "AND d.due_date IS NOT NULL AND d.due_date <= ?",
                (rs, i) -> {
                    LocalDate due = rs.getDate("due_date").toLocalDate();
                    return new DebtReminder(
                            rs.getObject("id", UUID.class),
                            rs.getString("counterparty"),
                            DebtDirection.valueOf(rs.getString("direction")),
                            due,
                            ChronoUnit.DAYS.between(today, due),
                            rs.getBigDecimal("remaining"),
                            rs.getString("currency"),
                            due.isBefore(today));
                },
                userId, Date.valueOf(end));
        return rows.stream()
                .filter(r -> r.amount().compareTo(BigDecimal.ZERO) > 0)
                .sorted(Comparator.comparing(DebtReminder::date))
                .toList();
    }
}
