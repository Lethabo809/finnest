package com.finnest.bank;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class CashFlowStreakInsight implements InsightProvider {

    @Override
    public List<Insight> build(InsightContext ctx) {
        YearMonth last = ctx.lastFullMonth();
        List<String> names = new ArrayList<>();
        List<BigDecimal> kepts = new ArrayList<>();
        for (int i = 2; i >= 0; i--) {
            YearMonth m = last.minusMonths(i);
            if (ctx.hasData(m)) {
                names.add(InsightFormat.month(m));
                kepts.add(ctx.income(m).subtract(ctx.spending(m)));
            }
        }
        if (names.size() < 2) {
            return List.of();
        }
        int positive = (int) kepts.stream().filter(k -> k.signum() > 0).count();
        BigDecimal max = kepts.stream().map(BigDecimal::abs).max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);

        List<Insight.Line> lines = new ArrayList<>();
        for (int i = 0; i < names.size(); i++) {
            BigDecimal k = kepts.get(i);
            double ratio = max.signum() == 0 ? 0.0 : k.abs().divide(max, 2, RoundingMode.HALF_UP).doubleValue();
            lines.add(new Insight.Line(names.get(i), InsightFormat.rand(k), null, ratio,
                    k.signum() > 0 ? "good" : "warn"));
        }
        String tone = positive == names.size() ? "good" : positive == 0 ? "warn" : "info";
        return List.of(new Insight("streak", tone, "Last " + names.size() + " months",
                "months you kept money", 60, positive + " of " + names.size(), null, lines));
    }
}
