package com.finnest.bank;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BankAccountRequest(
        @NotBlank @Size(max = 50) String bankName,
        @NotBlank @Size(max = 100) String nickname) {
}
