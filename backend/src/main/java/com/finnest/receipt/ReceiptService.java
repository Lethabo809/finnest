package com.finnest.receipt;

import com.finnest.storage.FileStorage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ReceiptService {

    private record Detected(String contentType, String ext) {
    }

    private final ReceiptRepository repo;
    private final FileStorage storage;
    private final ReceiptExtractor extractor;

    public ReceiptService(ReceiptRepository repo, FileStorage storage, ReceiptExtractor extractor) {
        this.repo = repo;
        this.storage = storage;
        this.extractor = extractor;
    }

    private static Detected detect(byte[] d) {
        if (d.length >= 3 && (d[0] & 0xFF) == 0xFF && (d[1] & 0xFF) == 0xD8 && (d[2] & 0xFF) == 0xFF) {
            return new Detected("image/jpeg", "jpg");
        }
        if (d.length >= 4 && (d[0] & 0xFF) == 0x89 && d[1] == 0x50 && d[2] == 0x4E && d[3] == 0x47) {
            return new Detected("image/png", "png");
        }
        if (d.length >= 4 && d[0] == 0x25 && d[1] == 0x50 && d[2] == 0x44 && d[3] == 0x46) {
            return new Detected("application/pdf", "pdf");
        }
        return null;
    }

    public Receipt upload(UUID userId, MultipartFile file, String retailer, LocalDate purchaseDate,
                          BigDecimal totalAmount, String category) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File is required");
        }
        byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        Detected type = detect(data);
        if (type == null) {
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Only JPEG, PNG and PDF files are allowed");
        }
        String name = file.getOriginalFilename();
        if (name == null || name.isBlank()) {
            name = "receipt." + type.ext();
        }
        if (name.length() > 255) {
            name = name.substring(name.length() - 255);
        }
        String key = userId + "/" + UUID.randomUUID() + "." + type.ext();
        storage.save(key, data);
        Receipt saved;
        try {
            Receipt receipt = new Receipt(userId, name, key, type.contentType(), data.length);
            receipt.update(retailer, purchaseDate, totalAmount, category, null);
            saved = repo.save(receipt);
        } catch (RuntimeException e) {
            storage.delete(key);
            throw e;
        }
        return extractor.extract(saved, false);
    }

    public Receipt reextract(UUID userId, UUID id) {
        return extractor.extract(get(userId, id), true);
    }

    public List<Receipt> search(UUID userId, String q, String category, LocalDate from, LocalDate to,
                                int page, int size) {
        Specification<Receipt> spec = (root, query, cb) -> cb.equal(root.get("userId"), userId);
        if (q != null && !q.isBlank()) {
            String like = "%" + q.trim().toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.<String>get("retailer")), like),
                    cb.like(cb.lower(root.<String>get("category")), like),
                    cb.like(cb.lower(root.<String>get("originalFilename")), like),
                    cb.like(cb.lower(root.<String>get("ocrText")), like)));
        }
        if (category != null && !category.isBlank()) {
            String cat = category.trim().toLowerCase();
            spec = spec.and((root, query, cb) -> cb.equal(cb.lower(root.<String>get("category")), cat));
        }
        if (from != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.<LocalDate>get("purchaseDate"), from));
        }
        if (to != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.<LocalDate>get("purchaseDate"), to));
        }
        int safeSize = Math.min(Math.max(size, 1), 100);
        int safePage = Math.max(page, 0);
        Sort sort = Sort.by(Sort.Order.desc("purchaseDate").nullsLast(), Sort.Order.desc("createdAt"));
        return repo.findAll(spec, PageRequest.of(safePage, safeSize, sort)).getContent();
    }

    public Receipt get(UUID userId, UUID id) {
        return repo.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Receipt not found"));
    }

    public InputStream openFile(Receipt receipt) {
        return storage.open(receipt.getStoredPath());
    }

    @Transactional
    public Receipt update(UUID userId, UUID id, ReceiptUpdateRequest req) {
        Receipt receipt = get(userId, id);
        receipt.update(req.retailer(), req.purchaseDate(), req.totalAmount(), req.category(), req.currency());
        return repo.save(receipt);
    }

    @Transactional
    public Receipt setProtection(UUID userId, UUID id, LocalDate warrantyExpiry, LocalDate returnDeadline) {
        Receipt receipt = get(userId, id);
        receipt.setProtection(warrantyExpiry, returnDeadline);
        return repo.save(receipt);
    }

    @Transactional
    public void delete(UUID userId, UUID id) {
        Receipt receipt = get(userId, id);
        repo.delete(receipt);
        storage.delete(receipt.getStoredPath());
    }
}