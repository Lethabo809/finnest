package com.finnest.bank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class StatementCoverageTest {

    private static final LocalDate TODAY = LocalDate.parse("2026-12-03");

    private static ImportPeriod p(String start, String end) {
        return new ImportPeriod(LocalDate.parse(start), LocalDate.parse(end));
    }

    @Test
    void windowIsTheLastThreeFullCalendarMonths() {
        ImportPeriod w = StatementCoverage.window(TODAY);

        assertEquals(LocalDate.parse("2026-09-01"), w.start());
        assertEquals(LocalDate.parse("2026-11-30"), w.end());
    }

    @Test
    void oneFileSpanningTheWholeWindowIsCovered() {
        StatementCoverage.Result r = StatementCoverage.check(TODAY, List.of(p("2026-06-02", "2026-12-02")));

        assertTrue(r.isCovered());
    }

    @Test
    void septemberAndOctoberOnlyLeavesNovemberMissing() {
        StatementCoverage.Result r = StatementCoverage.check(TODAY, List.of(p("2026-09-01", "2026-10-31")));

        assertFalse(r.isCovered());
        assertEquals(List.of(p("2026-11-01", "2026-11-30")), r.missing());
    }

    @Test
    void octoberAndNovemberOnlyLeavesSeptemberMissing() {
        StatementCoverage.Result r = StatementCoverage.check(TODAY, List.of(p("2026-10-01", "2026-11-30")));

        assertFalse(r.isCovered());
        assertEquals(List.of(p("2026-09-01", "2026-09-30")), r.missing());
    }

    @Test
    void aShortGapBetweenFilesIsForgiven() {
        StatementCoverage.Result r = StatementCoverage.check(TODAY,
                List.of(p("2026-09-01", "2026-11-10"), p("2026-11-14", "2026-11-30")));

        assertTrue(r.isCovered());
    }

    @Test
    void aLongGapBetweenFilesIsReported() {
        StatementCoverage.Result r = StatementCoverage.check(TODAY,
                List.of(p("2026-09-01", "2026-11-05"), p("2026-11-20", "2026-11-30")));

        assertEquals(List.of(p("2026-11-06", "2026-11-19")), r.missing());
    }

    @Test
    void startingAFewDaysLateIsForgiven() {
        StatementCoverage.Result r = StatementCoverage.check(TODAY, List.of(p("2026-09-04", "2026-11-30")));

        assertTrue(r.isCovered());
    }

    @Test
    void startingTooLateIsReported() {
        StatementCoverage.Result r = StatementCoverage.check(TODAY, List.of(p("2026-09-10", "2026-11-30")));

        assertEquals(List.of(p("2026-09-01", "2026-09-09")), r.missing());
    }

    @Test
    void noStatementsMissesTheWholeWindow() {
        StatementCoverage.Result r = StatementCoverage.check(TODAY, List.of());

        assertEquals(List.of(p("2026-09-01", "2026-11-30")), r.missing());
    }
}
