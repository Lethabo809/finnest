package com.finnest.bank;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class CategoryMoversInsight implements InsightProvider {

    private static final BigDecimal MIN_CHANGE = new BigDecimal("200");
    private static final int MIN_PERCENT = 20;

    private record Move(String category, BigDecimal now, BigDecimal avg, BigDecimal diff) {
    }

    @Override
    public List<Insight> build(InsightContext ctx) {
        YearMonth m = ctx.lastFullMonth();
        if (!ctx.hasData(m)) {
            return List.of();
        }
        List<Map<String, BigDecimal>> prior = new ArrayList<>();
        for (int i = 1; i <= 3; i++) {
            YearMonth p = m.minusMonths(i);
            if (ctx.spending(p).signum() > 0) {
                prior.add(ctx.spendingByCategory(p));
            }
        }
        if (prior.isEmpty()) {
            return List.of();
        }

        Map<String, BigDecimal> now = ctx.spendingByCategory(m);
        Set<String> cats = new HashSet<>(now.keySet());
        prior.forEach(p -> cats.addAll(p.keySet()));

        List<Move> moves = new ArrayList<>();
        for (String c : cats) {
            if (Categorizer.OTHER.equals(c)) {
                continue;
            }
            BigDecimal cur = now.getOrDefault(c, BigDecimal.ZERO);
            BigDecimal sum = BigDecimal.ZERO;
            for (Map<String, BigDecimal> p : prior) {
                sum = sum.add(p.getOrDefault(c, BigDecimal.ZERO));
            }
            BigDecimal avg = sum.divide(BigDecimal.valueOf(prior.size()), 2, RoundingMode.HALF_UP);
            BigDecimal diff = cur.subtract(avg);
            if (diff.abs().compareTo(MIN_CHANGE) < 0) {
                continue;
            }
            if (avg.signum() > 0 && InsightFormat.percent(diff.abs(), avg) < MIN_PERCENT) {
                continue;
            }
            moves.add(new Move(c, cur, avg, diff));
        }

        List<Move> shown = new ArrayList<>();
        moves.stream().filter(x -> x.diff().signum() > 0)
                .sorted(Comparator.comparing(Move::diff).reversed()).limit(3).forEach(shown::add);
        moves.stream().filter(x -> x.diff().signum() < 0)
                .sorted(Comparator.comparing(Move::diff)).limit(2).forEach(shown::add);
        if (shown.isEmpty()) {
            return List.of();
        }
        BigDecimal max = shown.stream().map(x -> x.diff().abs()).max(Comparator.naturalOrder()).orElse(BigDecimal.ONE);

        List<Insight.Line> lines = new ArrayList<>();
        for (Move x : shown) {
            boolean up = x.diff().signum() > 0;
            String note = x.avg().signum() == 0
                    ? "new"
                    : (up ? "\u25B2 " : "\u25BC ") + InsightFormat.percent(x.diff().abs(), x.avg()) + "%";
            double ratio = x.diff().abs().divide(max, 2, RoundingMode.HALF_UP).doubleValue();
            lines.add(new Insight.Line(x.category(), InsightFormat.rand(x.now()), note, ratio, up ? "warn" : "good"));
        }
        String body = "vs the last " + prior.size() + (prior.size() == 1 ? " month" : " months");
        return List.of(new Insight("movers", "info", "What changed in " + InsightFormat.month(m), body, 80,
                null, null, lines));
    }
}
