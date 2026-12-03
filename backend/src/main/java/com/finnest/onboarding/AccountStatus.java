package com.finnest.onboarding;

import com.finnest.bank.ImportPeriod;
import java.util.List;
import java.util.UUID;

public record AccountStatus(
        UUID id,
        String bankName,
        String nickname,
        boolean covered,
        List<ImportPeriod> missing,
        int importCount,
        boolean shortHistory) {
}
