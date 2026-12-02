package com.finnest.receipt;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record ReceiptResponse(
        UUID id,
        String originalFilename,
        String contentType,
        long sizeBytes,
        String retailer,
        LocalDate purchaseDate,
        BigDecimal totalAmount,
        String currency,
        String category,
        String extractionStatus,
        Instant createdAt,
        LocalDate warrantyExpiry,
        LocalDate returnDeadline) {

    public ReceiptResponse(
            UUID id,
            String originalFilename,
            String contentType,
            long sizeBytes,
            String retailer,
            LocalDate purchaseDate,
            BigDecimal totalAmount,
            String currency,
            String category,
            String extractionStatus,
            Instant createdAt) {
        this(id, originalFilename, contentType, sizeBytes, retailer, purchaseDate, totalAmount, currency,
                category, extractionStatus, createdAt, null, null);
    }

    public static ReceiptResponse from(Receipt r) {
        return new ReceiptResponse(
                r.getId(),
                r.getOriginalFilename(),
                r.getContentType(),
                r.getSizeBytes(),
                r.getRetailer(),
                r.getPurchaseDate(),
                r.getTotalAmount(),
                r.getCurrency(),
                r.getCategory(),
                r.getExtractionStatus(),
                r.getCreatedAt(),
                r.getWarrantyExpiry(),
                r.getReturnDeadline());
    }
}