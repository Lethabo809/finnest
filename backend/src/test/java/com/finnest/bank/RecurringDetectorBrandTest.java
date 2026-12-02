package com.finnest.bank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.finnest.bank.RecurringDetector.Tx;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class RecurringDetectorBrandTest {

    private static Tx tx(String date, String desc, String amount) {
        return new Tx(LocalDate.parse(date), desc, new BigDecimal(amount));
    }

    @Test
    void groupsNetflixAcrossDifferentCities() {
        List<RecurringPattern> result = RecurringDetector.detect(List.of(
                tx("2026-06-18", "Recurring Card Purchase: Netflix Amsterdam (Card 1234)", "-179.00"),
                tx("2026-07-17", "Recurring Card Purchase: Netflix Cape Town (Card 1234)", "-179.00"),
                tx("2026-08-18", "Recurring Card Purchase: Netflix Amsterdam (Card 1234)", "-179.00"),
                tx("2026-09-18", "Recurring Card Purchase: Netflix Los Gatos (Card 1234)", "-179.00"),
                tx("2026-10-18", "Recurring Card Purchase: Netflix Cape Town (Card 1234)", "-229.00"),
                tx("2026-11-16", "Recurring Card Purchase: Netflix Los Gatos (Card 1234)", "-179.00")));

        assertEquals(1, result.size());
        assertEquals("Netflix", result.get(0).merchant());
        assertEquals("MONTHLY", result.get(0).cycle());
    }

    @Test
    void detectsAppleDespiteExtraOneOffCharges() {
        List<RecurringPattern> result = RecurringDetector.detect(List.of(
                tx("2026-06-04", "Recurring Card Purchase: Apple.com Cork (Card 1234)", "-34.99"),
                tx("2026-07-05", "Recurring Card Purchase: Apple.com Cork (Card 1234)", "-34.99"),
                tx("2026-07-22", "Recurring Card Purchase: Apple.com Cork (Card 1234)", "-9.99"),
                tx("2026-08-01", "Recurring Card Purchase: Apple.com Cork (Card 1234)", "-199.99"),
                tx("2026-08-07", "Recurring Card Purchase: Apple.com Cork (Card 1234)", "-34.99"),
                tx("2026-09-05", "Recurring Card Purchase: Apple.com Cork (Card 1234)", "-37.99"),
                tx("2026-10-08", "Recurring Card Purchase: Apple.com Cork (Card 1234)", "-37.99"),
                tx("2026-11-10", "Recurring Card Purchase: Apple.com Cork (Card 1234)", "-37.99")));

        assertEquals(1, result.size());
        assertEquals("Apple", result.get(0).merchant());
        assertEquals("MONTHLY", result.get(0).cycle());
    }

    @Test
    void ignoresFeeLines() {
        List<RecurringPattern> result = RecurringDetector.detect(List.of(
                tx("2026-09-05", "International Processing Fee: Apple.com/bill", "-2.00"),
                tx("2026-10-08", "International Processing Fee: Apple.com/bill", "-2.00"),
                tx("2026-11-10", "International Processing Fee: Apple.com/bill", "-2.00")));

        assertTrue(result.isEmpty());
    }
}
