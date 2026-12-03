package com.finnest.onboarding;

import java.time.LocalDate;
import java.util.UUID;

public record UnassignedImport(UUID id, String filename, LocalDate periodStart, LocalDate periodEnd) {
}
