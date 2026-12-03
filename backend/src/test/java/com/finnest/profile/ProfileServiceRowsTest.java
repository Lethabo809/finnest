package com.finnest.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProfileServiceRowsTest {

    private static ProfileService.Stored stored(String key, String kind, String amount, boolean custom) {
        return new ProfileService.Stored(key, kind, "Label", new BigDecimal(amount), "MONTHLY", null, custom);
    }

    @Test
    void nothingIsAnsweredUntilTheUserAnswers() {
        List<ProfileRow> rows = ProfileService.buildRows(ProfileCatalog.INCOME, List.of());

        assertEquals(10, rows.size());
        assertTrue(rows.stream().noneMatch(ProfileRow::answered));
        assertFalse(ProfileService.allAnswered(rows));
    }

    @Test
    void anExplicitZeroCountsAsAnAnswer() {
        List<ProfileRow> rows = ProfileService.buildRows(ProfileCatalog.INCOME,
                List.of(stored("salary", "INCOME", "0.00", false)));

        ProfileRow salary = rows.get(0);
        assertEquals("salary", salary.key());
        assertTrue(salary.answered());
        assertEquals(0, salary.amount().compareTo(BigDecimal.ZERO));
    }

    @Test
    void everyRowAnsweredMeansComplete() {
        List<ProfileService.Stored> all = ProfileCatalog.EXPENSES.stream()
                .map(e -> stored(e.key(), "EXPENSE", "0.00", false)).toList();

        assertTrue(ProfileService.allAnswered(ProfileService.buildRows(ProfileCatalog.EXPENSES, all)));
    }

    @Test
    void customRowsComeAfterTheCommonOnes() {
        List<ProfileRow> rows = ProfileService.buildRows(ProfileCatalog.INCOME,
                List.of(stored("custom-1", "INCOME", "500.00", true)));

        assertEquals(11, rows.size());
        assertTrue(rows.get(10).custom());
        assertEquals("custom-1", rows.get(10).key());
    }

    @Test
    void expensesAreAlwaysMonthlyWithNoPayDay() {
        assertEquals("MONTHLY", ProfileService.frequencyFor("EXPENSE", "WEEKLY"));
        assertNull(ProfileService.dayFor("EXPENSE", "MONTHLY", 25));
    }

    @Test
    void onlyMonthlyIncomeKeepsAPayDay() {
        assertEquals(25, ProfileService.dayFor("INCOME", "MONTHLY", 25));
        assertNull(ProfileService.dayFor("INCOME", "WEEKLY", 25));
    }
}
