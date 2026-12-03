package com.finnest.bank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class StatementCoverageShortHistoryTest {

    private static final LocalDate TODAY = LocalDate.parse("2026-12-03");

    private static ImportPeriod p(String start, String end) {
        return new ImportPeriod(LocalDate.parse(start), LocalDate.parse(end));
    }

    @Test
    void newAccountOnlyNeedsLastFullMonth() {
        StatementCoverage.Result r = StatementCoverage.check(TODAY, List.of(p("2026-11-01", "2026-11-30")), true);

        assertTrue(r.isCovered());
    }

    @Test
    void newAccountWithNoStatementsMissesNovember() {
        StatementCoverage.Result r = StatementCoverage.check(TODAY, List.of(), true);

        assertEquals(List.of(p("2026-11-01", "2026-11-30")), r.missing());
    }
}
