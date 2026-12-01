package com.finnest.ocr;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ParsedReceipt(String retailer, LocalDate purchaseDate, BigDecimal total, String category) {
}
