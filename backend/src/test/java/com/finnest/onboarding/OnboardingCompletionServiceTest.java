package com.finnest.onboarding;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.finnest.profile.ProfileRow;
import com.finnest.profile.ProfileService;
import com.finnest.profile.ProfileView;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

class OnboardingCompletionServiceTest {

    private final JdbcTemplate jdbc = Mockito.mock(JdbcTemplate.class);
    private final OnboardingService onboarding = Mockito.mock(OnboardingService.class);
    private final ProfileService profile = Mockito.mock(ProfileService.class);
    private final OnboardingCompletionService service =
            new OnboardingCompletionService(jdbc, onboarding, profile);
    private final UUID userId = UUID.randomUUID();

    private static ProfileView view(boolean income, boolean expenses) {
        return new ProfileView(List.of(), List.of(), income, expenses);
    }

    private static OnboardingStatus status(boolean allReady) {
        return new OnboardingStatus(2, LocalDate.parse("2026-10-01"), LocalDate.parse("2026-11-30"),
                List.of(), List.of(), allReady ? 2 : 1, allReady);
    }

    @Test
    void weeklyAmountsBecomeMonthly() {
        assertEquals(new BigDecimal("433.33"), OnboardingCompletionService.toMonthly(new BigDecimal("100"), "WEEKLY"));
    }

    @Test
    void everyTwoWeeksBecomesMonthly() {
        assertEquals(new BigDecimal("2166.67"),
                OnboardingCompletionService.toMonthly(new BigDecimal("1000"), "BIWEEKLY"));
    }

    @Test
    void yearlyAmountsAreDividedByTwelve() {
        assertEquals(new BigDecimal("100.00"), OnboardingCompletionService.toMonthly(new BigDecimal("1200"), "ANNUAL"));
    }

    @Test
    void monthlyTotalSkipsUnansweredRows() {
        List<ProfileRow> rows = List.of(
                new ProfileRow("a", "A", false, true, new BigDecimal("100"), "WEEKLY", null),
                new ProfileRow("b", "B", false, false, null, "MONTHLY", null),
                new ProfileRow("c", "C", false, true, new BigDecimal("50.00"), "MONTHLY", null));

        assertEquals(new BigDecimal("483.33"), OnboardingCompletionService.monthlyTotal(rows));
    }

    @Test
    void cannotFinishWhileExpensesAreIncomplete() {
        Mockito.when(onboarding.status(userId)).thenReturn(status(true));
        Mockito.when(profile.view(userId)).thenReturn(view(true, false));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.finish(userId));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void cannotFinishWhileAnAccountIsNotCovered() {
        Mockito.when(onboarding.status(userId)).thenReturn(status(false));
        Mockito.when(profile.view(userId)).thenReturn(view(true, true));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.finish(userId));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void canFinishWhenEverythingIsComplete() {
        Mockito.when(onboarding.status(userId)).thenReturn(status(true));
        Mockito.when(profile.view(userId)).thenReturn(view(true, true));

        assertDoesNotThrow(() -> service.finish(userId));
    }
}
