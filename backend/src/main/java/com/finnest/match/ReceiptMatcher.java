package com.finnest.match;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class ReceiptMatcher {

    public record Rx(UUID id, String retailer, LocalDate date, BigDecimal total) {
    }

    public record Tx(UUID id, LocalDate date, String description, BigDecimal amount) {
    }

    public record Candidate(UUID transactionId, LocalDate date, String description, BigDecimal amount, int score) {
    }

    private static final BigDecimal TOLERANCE = new BigDecimal("0.01");

    private ReceiptMatcher() {
    }

    public static List<Candidate> candidates(Rx r, List<Tx> txs) {
        List<Candidate> out = new ArrayList<>();
        for (Tx t : txs) {
            if (t.amount().signum() >= 0) {
                continue;
            }
            if (t.amount().abs().subtract(r.total().abs()).abs().compareTo(TOLERANCE) > 0) {
                continue;
            }
            long diff = ChronoUnit.DAYS.between(r.date(), t.date());
            if (diff < -1 || diff > 5) {
                continue;
            }
            int score = 60 + switch ((int) Math.abs(diff)) {
                case 0 -> 30;
                case 1 -> 25;
                case 2 -> 20;
                case 3 -> 10;
                default -> 5;
            };
            if (mentions(t.description(), r.retailer())) {
                score += 10;
            }
            out.add(new Candidate(t.id(), t.date(), t.description(), t.amount(), score));
        }
        out.sort(Comparator.comparingInt(Candidate::score).reversed().thenComparing(Candidate::date));
        return out.size() > 3 ? new ArrayList<>(out.subList(0, 3)) : out;
    }

    static boolean mentions(String description, String retailer) {
        if (description == null || retailer == null) {
            return false;
        }
        String d = description.toLowerCase(Locale.ENGLISH);
        for (String w : retailer.toLowerCase(Locale.ENGLISH).replaceAll("[^a-z ]", " ").split("\\s+")) {
            if (w.length() >= 4 && d.contains(w)) {
                return true;
            }
        }
        return false;
    }
}
