package com.finnest.subscription;

import java.math.BigDecimal;

public record CurrencyTotal(String currency, BigDecimal monthly, BigDecimal annual, int count) {
}
