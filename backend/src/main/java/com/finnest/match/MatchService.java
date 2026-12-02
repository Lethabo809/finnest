package com.finnest.match;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MatchService {

    public record ReceiptInfo(UUID id, String retailer, LocalDate date, BigDecimal total) {
    }

    public record Suggestion(ReceiptInfo receipt, List<ReceiptMatcher.Candidate> candidates) {
    }

    public record Link(UUID receiptId, UUID transactionId, String retailer, LocalDate receiptDate,
                       BigDecimal total, LocalDate txDate, String description, BigDecimal amount) {
    }

    private final JdbcTemplate jdbc;

    public MatchService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Suggestion> suggestions(UUID userId) {
        List<ReceiptMatcher.Rx> receipts = jdbc.query(
                "select id, retailer, purchase_date, total_amount from receipts r "
                        + "where r.user_id = ? and r.total_amount is not null and r.purchase_date is not null "
                        + "and not exists (select 1 from receipt_links l where l.receipt_id = r.id) "
                        + "order by r.purchase_date desc limit 100",
                (rs, i) -> new ReceiptMatcher.Rx(rs.getObject("id", UUID.class), rs.getString("retailer"),
                        rs.getObject("purchase_date", LocalDate.class), rs.getBigDecimal("total_amount")),
                userId);
        if (receipts.isEmpty()) {
            return List.of();
        }
        LocalDate min = receipts.stream().map(ReceiptMatcher.Rx::date).min(LocalDate::compareTo).get().minusDays(1);
        LocalDate max = receipts.stream().map(ReceiptMatcher.Rx::date).max(LocalDate::compareTo).get().plusDays(5);
        List<ReceiptMatcher.Tx> txs = jdbc.query(
                "select id, tx_date, description, amount from bank_transactions t "
                        + "where t.user_id = ? and t.amount < 0 and t.tx_date between ? and ? "
                        + "and not exists (select 1 from receipt_links l where l.transaction_id = t.id)",
                (rs, i) -> new ReceiptMatcher.Tx(rs.getObject("id", UUID.class),
                        rs.getObject("tx_date", LocalDate.class), rs.getString("description"),
                        rs.getBigDecimal("amount")),
                userId, min, max);

        List<Suggestion> out = new ArrayList<>();
        for (ReceiptMatcher.Rx r : receipts) {
            List<ReceiptMatcher.Candidate> c = ReceiptMatcher.candidates(r, txs);
            if (!c.isEmpty()) {
                out.add(new Suggestion(new ReceiptInfo(r.id(), r.retailer(), r.date(), r.total()), c));
            }
        }
        return out;
    }

    public List<Link> links(UUID userId) {
        return jdbc.query(
                "select l.receipt_id, l.transaction_id, r.retailer, r.purchase_date, r.total_amount, "
                        + "t.tx_date, t.description, t.amount "
                        + "from receipt_links l join receipts r on r.id = l.receipt_id "
                        + "join bank_transactions t on t.id = l.transaction_id "
                        + "where l.user_id = ? order by l.created_at desc",
                (rs, i) -> new Link(rs.getObject("receipt_id", UUID.class), rs.getObject("transaction_id", UUID.class),
                        rs.getString("retailer"), rs.getObject("purchase_date", LocalDate.class),
                        rs.getBigDecimal("total_amount"), rs.getObject("tx_date", LocalDate.class),
                        rs.getString("description"), rs.getBigDecimal("amount")),
                userId);
    }

    public void link(UUID userId, UUID receiptId, UUID transactionId) {
        int rows;
        try {
            rows = jdbc.update(
                    "insert into receipt_links (receipt_id, transaction_id, user_id) "
                            + "select r.id, t.id, r.user_id from receipts r, bank_transactions t "
                            + "where r.id = ? and t.id = ? and r.user_id = ? and t.user_id = ?",
                    receiptId, transactionId, userId, userId);
        } catch (DuplicateKeyException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Already linked");
        }
        if (rows == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Receipt or transaction not found");
        }
    }

    public void unlink(UUID userId, UUID receiptId) {
        jdbc.update("delete from receipt_links where receipt_id = ? and user_id = ?", receiptId, userId);
    }
}
