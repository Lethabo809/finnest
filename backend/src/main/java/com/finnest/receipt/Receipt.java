package com.finnest.receipt;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "receipts")
public class Receipt {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "original_filename", nullable = false)
    private String originalFilename;

    @Column(name = "stored_path", nullable = false, length = 500)
    private String storedPath;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(name = "retailer")
    private String retailer;

    @Column(name = "purchase_date")
    private LocalDate purchaseDate;

    @Column(name = "total_amount", precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "category", length = 100)
    private String category;

    @Column(name = "ocr_text", columnDefinition = "text")
    private String ocrText;

    @Column(name = "extraction_status", nullable = false, length = 20)
    private String extractionStatus;

    @Column(name = "warranty_expiry")
    private LocalDate warrantyExpiry;

    @Column(name = "return_deadline")
    private LocalDate returnDeadline;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Receipt() {
    }

    public Receipt(UUID userId, String originalFilename, String storedPath, String contentType, long sizeBytes) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.originalFilename = originalFilename;
        this.storedPath = storedPath;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.currency = "ZAR";
        this.extractionStatus = "PENDING";
        this.createdAt = Instant.now();
    }

    private static String clean(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    public void update(String retailer, LocalDate purchaseDate, BigDecimal totalAmount, String category, String currency) {
        this.retailer = clean(retailer);
        this.purchaseDate = purchaseDate;
        this.totalAmount = totalAmount;
        this.category = clean(category);
        if (currency != null) {
            this.currency = currency;
        }
    }

    public void setProtection(LocalDate warrantyExpiry, LocalDate returnDeadline) {
        this.warrantyExpiry = warrantyExpiry;
        this.returnDeadline = returnDeadline;
    }

    public void applyExtraction(String text, String retailer, LocalDate purchaseDate, BigDecimal totalAmount, String category) {
        this.ocrText = text == null ? null : text.replace("\u0000", "");
        if (this.retailer == null) {
            this.retailer = clean(retailer);
        }
        if (this.purchaseDate == null) {
            this.purchaseDate = purchaseDate;
        }
        if (this.totalAmount == null) {
            this.totalAmount = totalAmount;
        }
        if (this.category == null) {
            this.category = clean(category);
        }
        this.extractionStatus = "EXTRACTED";
    }

    public void overwriteExtraction(String text, String retailer, LocalDate purchaseDate, BigDecimal totalAmount, String category) {
        this.ocrText = text == null ? null : text.replace("\u0000", "");
        if (clean(retailer) != null) {
            this.retailer = clean(retailer);
        }
        if (purchaseDate != null) {
            this.purchaseDate = purchaseDate;
        }
        if (totalAmount != null) {
            this.totalAmount = totalAmount;
        }
        if (clean(category) != null) {
            this.category = clean(category);
        }
        this.extractionStatus = "EXTRACTED";
    }

    public void markExtractionFailed() {
        this.extractionStatus = "FAILED";
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getOriginalFilename() {
        return originalFilename;
    }

    public String getStoredPath() {
        return storedPath;
    }

    public String getContentType() {
        return contentType;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public String getRetailer() {
        return retailer;
    }

    public LocalDate getPurchaseDate() {
        return purchaseDate;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public String getCurrency() {
        return currency;
    }

    public String getCategory() {
        return category;
    }

    public String getOcrText() {
        return ocrText;
    }

    public String getExtractionStatus() {
        return extractionStatus;
    }

    public LocalDate getWarrantyExpiry() {
        return warrantyExpiry;
    }

    public LocalDate getReturnDeadline() {
        return returnDeadline;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}