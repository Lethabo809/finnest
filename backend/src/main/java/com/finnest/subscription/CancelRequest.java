package com.finnest.subscription;

import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record CancelRequest(@Size(max = 255) String confirmationNumber, LocalDate cancelledOn) {
}
