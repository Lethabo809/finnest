package com.finnest.onboarding;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record AccountCountRequest(@Min(1) @Max(10) int count) {
}
