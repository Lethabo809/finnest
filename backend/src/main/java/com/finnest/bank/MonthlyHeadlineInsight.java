package com.finnest.bank;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class MonthlyHeadlineInsight implements InsightProvider {

    @Override
    public List<Insight> build(InsightContext ctx) {
        YearMonth m = ctx.lastFullMonth();
        if (!ctx.hasData(m)) {
            return List.of();
        }
        BigDecimal in = ctx.income(m);
        BigDecimal out = ctx.spending(m);
        BigDecimal kept = in.subtract(out);
        String name = InsightFormat.month(m);
        List<Insight.Line> lines = List.of(
                new Insight.Line("Earned", InsightFormat.rand(in), null, null, null),
                new Insight.Line("Spent", InsightFormat.rand(out), null, null, null));

        if (in.signum() == 0) {
            return List.of(new Insight("headline", "info", name, "spent, no income found", 100,
                    InsightFormat.rand(out), null, lines));
        }
        double ratio = Math.min(1.0, out.divide(in, 2, RoundingMode.HALF_UP).doubleValue());
        if (kept.signum() < 0) {
            return List.of(new Insight("headline", "warn", name, "overspent", 100,
                    InsightFormat.rand(kept), 1.0, lines));
        }
        int rate = InsightFormat.percent(kept, in);
        return List.of(new Insight("headline", rate >= 10 ? "good" : "info", name,
                "kept (" + rate + "%)", 100, InsightFormat.rand(kept), ratio, lines));
    }
}
