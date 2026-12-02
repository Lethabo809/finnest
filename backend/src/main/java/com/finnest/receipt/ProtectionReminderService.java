package com.finnest.receipt;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class ProtectionReminderService {

    private static final ZoneId ZONE = ZoneId.of("Africa/Johannesburg");

    private record Row(UUID id, String name, BigDecimal amount, String currency,
                       LocalDate returnDeadline, LocalDate warrantyExpiry) {
    }

    private final JdbcTemplate jdbc;

    public ProtectionReminderService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static LocalDate local(Date d) {
        return d == null ? null : d.toLocalDate();
    }

    private static boolean inWindow(LocalDate d, LocalDate today, LocalDate end) {
        return d != null && !d.isBefore(today) && !d.isAfter(end);
    }

    public List<ProtectionReminder> upcoming(UUID userId, int days) {
        int window = Math.min(Math.max(days, 1), 365);
        LocalDate today = LocalDate.now(ZONE);
        LocalDate end = today.plusDays(window);
        List<Row> rows = jdbc.query(
                "SELECT id, COALESCE(NULLIF(retailer, ''), original_filename) AS name, total_amount, currency, "
                        + "return_deadline, warranty_expiry FROM receipts WHERE user_id = ? "
                        + "AND ((return_deadline BETWEEN ? AND ?) OR (warranty_expiry BETWEEN ? AND ?))",
                (rs, i) -> new Row(
                        rs.getObject("id", UUID.class),
                        rs.getString("name"),
                        rs.getBigDecimal("total_amount"),
                        rs.getString("currency"),
                        local(rs.getDate("return_deadline")),
                        local(rs.getDate("warranty_expiry"))),
                userId, Date.valueOf(today), Date.valueOf(end), Date.valueOf(today), Date.valueOf(end));

        List<ProtectionReminder> out = new ArrayList<>();
        for (Row r : rows) {
            String currency = r.currency() == null ? "ZAR" : r.currency();
            if (inWindow(r.returnDeadline(), today, end)) {
                out.add(new ProtectionReminder(r.id(), r.name(), "RETURN_DEADLINE", r.returnDeadline(),
                        ChronoUnit.DAYS.between(today, r.returnDeadline()), r.amount(), currency));
            }
            if (inWindow(r.warrantyExpiry(), today, end)) {
                out.add(new ProtectionReminder(r.id(), r.name(), "WARRANTY_EXPIRY", r.warrantyExpiry(),
                        ChronoUnit.DAYS.between(today, r.warrantyExpiry()), r.amount(), currency));
            }
        }
        out.sort(Comparator.comparing(ProtectionReminder::date));
        return out;
    }
}