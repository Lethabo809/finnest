package com.finnest.bank;

import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class RecurringService {

    private final JdbcTemplate jdbc;

    public RecurringService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<RecurringPattern> detect(UUID userId) {
        List<RecurringDetector.Tx> txs = jdbc.query(
                "SELECT tx_date, description, amount FROM bank_transactions WHERE user_id = ? ORDER BY tx_date",
                (rs, i) -> new RecurringDetector.Tx(
                        rs.getDate("tx_date").toLocalDate(),
                        rs.getString("description"),
                        rs.getBigDecimal("amount")),
                userId);
        return RecurringDetector.detect(txs);
    }
}
