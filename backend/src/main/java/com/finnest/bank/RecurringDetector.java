package com.finnest.bank;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class RecurringDetector {

    public record Tx(LocalDate date, String description, BigDecimal amount) {
    }

    private RecurringDetector() {
    }

    static String normalize(String d) {
        String s = d == null ? "" : d.toLowerCase().replaceAll("[^a-z ]", " ");
        s = s.replaceAll("\\b(com|za|co|www|pty|ltd|payment|purchase|debit|order)\\b", " ");
        return s.replaceAll("\\s+", " ").trim();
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

    public static List<RecurringPattern> detect(List<Tx> all) {
        Map<String, List<Tx>> groups = new LinkedHashMap<>();
        for (Tx t : all) {
            if (t.amount().signum() >= 0) {
                continue;
            }
            String key = normalize(t.description());
            if (key.isEmpty()) {
                continue;
            }
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(t);
        }
        List<RecurringPattern> out = new ArrayList<>();
        for (Map.Entry<String, List<Tx>> e : groups.entrySet()) {
            RecurringPattern p = analyse(e.getKey(), e.getValue());
            if (p != null) {
                out.add(p);
            }
        }
        out.sort(Comparator.comparing(RecurringPattern::lastDate).reversed());
        return out;
    }

    private static RecurringPattern analyse(String key, List<Tx> list) {
        List<Tx> txs = new ArrayList<>(list);
        txs.sort(Comparator.comparing(Tx::date));
        int n = txs.size();
        if (n < 2) {
            return null;
        }
        List<Long> gaps = new ArrayList<>();
        for (int i = 1; i < n; i++) {
            gaps.add(ChronoUnit.DAYS.between(txs.get(i - 1).date(), txs.get(i).date()));
        }
        List<Long> sorted = new ArrayList<>(gaps);
        Collections.sort(sorted);
        long median = sorted.get(sorted.size() / 2);
        String cycle;
        if (median >= 26 && median <= 35 && n >= 3) {
            cycle = "MONTHLY";
        } else if (median >= 355 && median <= 375) {
            cycle = "ANNUAL";
        } else {
            return null;
        }

        BigDecimal latest = txs.get(n - 1).amount().abs();
        int run = n - 1;
        while (run > 0 && txs.get(run - 1).amount().compareTo(txs.get(n - 1).amount()) == 0) {
            run--;
        }
        boolean changed = run > 0;
        BigDecimal previous = changed ? txs.get(run - 1).amount().abs() : null;
        LocalDate changedOn = changed ? txs.get(run).date() : null;

        boolean duplicate = false;
        for (int i = 1; i < n; i++) {
            boolean close = gaps.get(i - 1) <= 5;
            boolean same = txs.get(i).amount().compareTo(txs.get(i - 1).amount()) == 0;
            if (close && same) {
                duplicate = true;
            }
        }

        LocalDate last = txs.get(n - 1).date();
        LocalDate next = "MONTHLY".equals(cycle) ? last.plusMonths(1) : last.plusYears(1);
        return new RecurringPattern(title(key), cycle, n, latest, last, next,
                changed, previous, changedOn, duplicate, "DETECTED");
    }
}
