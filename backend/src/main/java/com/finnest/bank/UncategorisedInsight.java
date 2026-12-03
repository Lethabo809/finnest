package com.finnest.bank;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class UncategorisedInsight implements InsightProvider {

    private static final int MIN_SHARE = 25;

    @Override
    public List<Insight> build(InsightContext ctx) {
        YearMonth m = ctx.lastFullMonth();
        BigDecimal spent = ctx.spending(m);
        if (spent.signum() == 0) {
            return List.of();
        }
        Map<String, BigDecimal> byMerchant = new HashMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (InsightContext.Tx t : ctx.inMonth(m)) {
            if (t.amount().signum() < 0 && Categorizer.OTHER.equals(t.category())) {
                BigDecimal v = t.amount().abs();
                total = total.add(v);
                byMerchant.merge(InsightFormat.title(t.merchant()), v, BigDecimal::add);
            }
        }
        int share = InsightFormat.percent(total, spent);
        if (share < MIN_SHARE) {
            return List.of();
        }
        List<Map.Entry<String, BigDecimal>> top = byMerchant.entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .limit(3).toList();
        BigDecimal max = top.get(0).getValue();
        List<Insight.Line> lines = new ArrayList<>();
        for (Map.Entry<String, BigDecimal> e : top) {
            double ratio = e.getValue().divide(max, 2, RoundingMode.HALF_UP).doubleValue();
            lines.add(new Insight.Line(e.getKey(), InsightFormat.rand(e.getValue()), null, ratio, "warn"));
        }
        return List.of(new Insight("uncategorised", "warn", "Uncategorised spending",
                InsightFormat.rand(total) + " has no category. Check the Review tab.", 70,
                share + "%", share / 100.0, lines));
    }
}
