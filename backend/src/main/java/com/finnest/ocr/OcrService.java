package com.finnest.ocr;

public interface OcrService {

    String extractText(byte[] data, String contentType);
}
