package com.finnest.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ProfileCatalogTest {

    @Test
    void hasTenIncomeAndEighteenExpenseRows() {
        assertEquals(10, ProfileCatalog.INCOME.size());
        assertEquals(18, ProfileCatalog.EXPENSES.size());
    }

    @Test
    void keysAreUnique() {
        Set<String> keys = new HashSet<>();
        ProfileCatalog.INCOME.forEach(e -> keys.add(e.key()));
        ProfileCatalog.EXPENSES.forEach(e -> keys.add(e.key()));
        assertEquals(28, keys.size());
    }

    @Test
    void unknownKeyIsNotFound() {
        assertNull(ProfileCatalog.find("not-a-row"));
    }
}
