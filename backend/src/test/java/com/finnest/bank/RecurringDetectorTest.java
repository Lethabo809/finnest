package com.finnest.bank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.finnest.bank.RecurringDetector.Tx;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class RecurringDetectorTest {

    private static Tx tx(String date, String desc, String amount) {
        return new Tx(LocalDate.parse(date), desc, new BigDecimal(amount));
    }

    @Test
    void detectsMonthlySubscriptionWithPriceIncrease() {
        List<RecurringPattern> result = RecurringDetector.detect(List.of(
                tx("2026-08-05", "NETFLIX.COM", "-99.00"),
                tx("2026-09-05", "NETFLIX.COM", "-99.00"),
                tx("2026-10-05", "NETFLIX.COM", "-129.00"),
                tx("2026-11-05", "NETFLIX.COM", "-129.00")));

        assertEquals(1, result.size());
        RecurringPattern p = result.get(0);
        assertEquals("Netflix", p.merchant());
        assertEquals("MONTHLY", p.cycle());
        assertTrue(p.priceChanged());
        assertEquals(new BigDecimal("99.00"), p.previousAmount());
        assertEquals(new BigDecimal("129.00"), p.latestAmount());
        assertEquals(LocalDate.parse("2026-10-05"), p.changedOn());
        assertEquals(LocalDate.parse("2026-12-05"), p.nextExpected());
    }

    @Test
    void detectsAnnualRenewalFromTwoCharges() {
        List<RecurringPattern> result = RecurringDetector.detect(List.of(
                tx("2025-03-10", "DOMAIN RENEWAL", "-250.00"),
                tx("2026-03-10", "DOMAIN RENEWAL", "-250.00")));

        assertEquals(1, result.size());
        assertEquals("ANNUAL", result.get(0).cycle());
        assertEquals(LocalDate.parse("2027-03-10"), result.get(0).nextExpected());
    }

    @Test
    void ignoresIrregularSpendingAndIncome() {
        List<RecurringPattern> result = RecurringDetector.detect(List.of(
                tx("2026-11-01", "CHECKERS", "-310.00"),
                tx("2026-11-09", "CHECKERS", "-120.00"),
                tx("2026-11-20", "CHECKERS", "-85.00"),
                tx("2026-10-25", "SALARY", "20000.00"),
                tx("2026-11-25", "SALARY", "20000.00"),
                tx("2026-12-25", "SALARY", "20000.00")));

        assertTrue(result.isEmpty());
    }

    @Test
    void flagsPossibleDuplicateWhenSameAmountChargedTwiceWithinDays() {
        List<RecurringPattern> result = RecurringDetector.detect(List.of(
                tx("2026-08-05", "SPOTIFY", "-60.00"),
                tx("2026-09-05", "SPOTIFY", "-60.00"),
                tx("2026-09-07", "SPOTIFY", "-60.00"),
                tx("2026-10-05", "SPOTIFY", "-60.00")));

        assertEquals(1, result.size());
        assertTrue(result.get(0).possibleDuplicate());
        assertFalse(result.get(0).priceChanged());
    }
}
