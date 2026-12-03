package com.finnest.onboarding;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record AssignImportRequest(@NotNull UUID accountId) {
}
