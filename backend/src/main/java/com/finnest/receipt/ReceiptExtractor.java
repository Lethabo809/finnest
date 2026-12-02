package com.finnest.receipt;

import com.finnest.ocr.GeminiReceiptReader;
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
    private final GeminiReceiptReader vision;
    private final FileStorage storage;
    private final ReceiptRepository repo;

    public ReceiptExtractor(OcrService ocr, GeminiReceiptReader vision, FileStorage storage, ReceiptRepository repo) {
        this.ocr = ocr;
        this.vision = vision;
        this.storage = storage;
        this.repo = repo;
    }

    public Receipt extract(Receipt receipt, boolean overwrite) {
        try (InputStream in = storage.open(receipt.getStoredPath())) {
            byte[] data = in.readAllBytes();
            if (!applyVision(receipt, data, overwrite)) {
                applyTesseract(receipt, data);
            }
        } catch (Exception e) {
            log.warn("Extraction failed for receipt {}: {}", receipt.getId(), e.getMessage());
            receipt.markExtractionFailed();
        }
        return repo.save(receipt);
    }

    private boolean applyVision(Receipt receipt, byte[] data, boolean overwrite) {
        if (!vision.isEnabled()) {
            return false;
        }
        try {
            GeminiReceiptReader.Reading r = vision.read(data, receipt.getContentType());
            if (r == null) {
                return false;
            }
            ParsedReceipt p = r.parsed();
            if (overwrite) {
                receipt.overwriteExtraction(r.text(), p.retailer(), p.purchaseDate(), p.total(), p.category());
            } else {
                receipt.applyExtraction(r.text(), p.retailer(), p.purchaseDate(), p.total(), p.category());
            }
            return true;
        } catch (Exception e) {
            log.warn("Vision extraction failed for receipt {}, falling back to Tesseract: {}",
                    receipt.getId(), e.getMessage());
            return false;
        }
    }

    private void applyTesseract(Receipt receipt, byte[] data) {
        String text = ocr.extractText(data, receipt.getContentType());
        if (text == null || text.isBlank()) {
            receipt.markExtractionFailed();
            return;
        }
        ParsedReceipt parsed = ReceiptParser.parse(text);
        receipt.applyExtraction(text, parsed.retailer(), parsed.purchaseDate(), parsed.total(), parsed.category());
    }
}
