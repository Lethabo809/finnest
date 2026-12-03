package com.finnest.onboarding;

import java.time.LocalDate;
import java.util.List;

public record OnboardingStatus(
        Integer declaredAccountCount,
        LocalDate windowStart,
        LocalDate windowEnd,
        List<AccountStatus> accounts,
        List<UnassignedImport> unassignedImports,
        int readyCount,
        boolean allReady) {
}
