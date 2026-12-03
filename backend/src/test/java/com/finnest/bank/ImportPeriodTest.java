package com.finnest.bank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class ImportPeriodTest {

    @Test
    void findsEarliestAndLatestDateInAnyOrder() {
        ImportPeriod p = ImportPeriod.of(List.of(
                LocalDate.parse("2026-11-20"),
                LocalDate.parse("2026-10-02"),
                LocalDate.parse("2026-11-30")));

        assertEquals(LocalDate.parse("2026-10-02"), p.start());
        assertEquals(LocalDate.parse("2026-11-30"), p.end());
    }

    @Test
    void emptyListGivesNoPeriod() {
        ImportPeriod p = ImportPeriod.of(List.of());

        assertNull(p.start());
        assertNull(p.end());
    }
}
