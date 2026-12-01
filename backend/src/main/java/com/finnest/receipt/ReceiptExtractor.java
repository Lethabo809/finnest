package com.finnest.receipt;

import com.finnest.ocr.OcrService;
import com.finnest.ocr.ParsedReceipt;
import com.finnest.ocr.ReceiptParser;
import com.finnest.storage.FileStorage;
import java.io.InputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ReceiptExtractor {

    private static final Logger log = LoggerFactory.getLogger(ReceiptExtractor.class);

    private final OcrService ocr;
    private final FileStorage storage;
    private final ReceiptRepository repo;

    public ReceiptExtractor(OcrService ocr, FileStorage storage, ReceiptRepository repo) {
        this.ocr = ocr;
        this.storage = storage;
        this.repo = repo;
    }

    public Receipt extract(Receipt receipt) {
        try (InputStream in = storage.open(receipt.getStoredPath())) {
            String text = ocr.extractText(in.readAllBytes(), receipt.getContentType());
            if (text == null || text.isBlank()) {
                receipt.markExtractionFailed();
            } else {
                ParsedReceipt parsed = ReceiptParser.parse(text);
                receipt.applyExtraction(text, parsed.retailer(), parsed.purchaseDate(), parsed.total(), parsed.category());
            }
        } catch (Exception e) {
            log.warn("Extraction failed for receipt {}: {}", receipt.getId(), e.getMessage());
            receipt.markExtractionFailed();
        }
        return repo.save(receipt);
    }
}
