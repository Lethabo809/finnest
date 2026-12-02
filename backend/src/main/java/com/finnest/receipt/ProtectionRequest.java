package com.finnest.receipt;

import java.time.LocalDate;

public record ProtectionRequest(LocalDate warrantyExpiry, LocalDate returnDeadline) {
}