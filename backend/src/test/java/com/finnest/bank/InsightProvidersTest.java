package com.finnest.bank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class InsightProvidersTest {

    private static final LocalDate TODAY = LocalDate.parse("2026-12-03");

    private static InsightContext.Tx tx(String date, String amount, String category) {
        return new InsightContext.Tx(LocalDate.parse(date), "x", new BigDecimal(amount), category, "x");
    }

    private static InsightContext ctx(InsightContext.Tx... txs) {
        return new InsightContext(UUID.randomUUID(), TODAY, List.of(txs));
    }

    @Test
    void headlineReportsWhatWasKept() {
        Insight i = new MonthlyHeadlineInsight()
                .build(ctx(tx("2026-11-05", "10000", "Income"), tx("2026-11-10", "-9600", "Groceries"))).get(0);

        assertEquals("info", i.tone());
        assertEquals("November", i.title());
        assertTrue(i.body().contains("(4%)"));
    }

    @Test
    void headlineWarnsWhenOverspent() {
        Insight i = new MonthlyHeadlineInsight()
                .build(ctx(tx("2026-11-05", "1000", "Income"), tx("2026-11-10", "-1500", "Groceries"))).get(0);

        assertEquals("warn", i.tone());
    }

    @Test
    void headlineIsEmptyWithoutLastMonthData() {
        assertTrue(new MonthlyHeadlineInsight().build(ctx(tx("2026-10-05", "1000", "Income"))).isEmpty());
    }

    @Test
    void moversShowsABigIncrease() {
        List<Insight> r = new CategoryMoversInsight()
                .build(ctx(tx("2026-10-10", "-500", "Takeaways"), tx("2026-11-10", "-1500", "Takeaways")));

        assertEquals(1, r.size());
        assertEquals("Takeaways", r.get(0).lines().get(0).label());
    }

    @Test
    void moversIgnoresSmallChanges() {
        List<Insight> r = new CategoryMoversInsight()
                .build(ctx(tx("2026-10-10", "-1000", "Groceries"), tx("2026-11-10", "-1100", "Groceries")));

        assertTrue(r.isEmpty());
    }

    @Test
    void uncategorisedShowsWhenItIsALargeShare() {
        List<Insight> r = new UncategorisedInsight()
                .build(ctx(tx("2026-11-10", "-3000", Categorizer.OTHER), tx("2026-11-11", "-1000", "Groceries")));

        assertEquals(1, r.size());
        assertEquals("75%", r.get(0).big());
    }

    @Test
    void uncategorisedStaysQuietWhenSmall() {
        List<Insight> r = new UncategorisedInsight()
                .build(ctx(tx("2026-11-10", "-100", Categorizer.OTHER), tx("2026-11-11", "-1000", "Groceries")));

        assertTrue(r.isEmpty());
    }

    @Test
    void streakCountsMonthsWhereMoneyWasKept() {
        Insight i = new CashFlowStreakInsight().build(ctx(
                tx("2026-09-01", "1000", "Income"), tx("2026-09-02", "-500", "Groceries"),
                tx("2026-10-01", "1000", "Income"), tx("2026-10-02", "-1500", "Groceries"),
                tx("2026-11-01", "1000", "Income"), tx("2026-11-02", "-500", "Groceries"))).get(0);

        assertEquals("2 of 3", i.big());
        assertEquals("info", i.tone());
    }
}
