package com.finnest.receipt;

import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.core.io.InputStreamResource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/receipts")
public class ReceiptController {

    private final ReceiptService service;

    public ReceiptController(ReceiptService service) {
        this.service = service;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ReceiptResponse upload(@AuthenticationPrincipal UUID userId,
                                  @RequestParam("file") MultipartFile file,
                                  @RequestParam(required = false) String retailer,
                                  @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate purchaseDate,
                                  @RequestParam(required = false) BigDecimal totalAmount,
                                  @RequestParam(required = false) String category) {
        return ReceiptResponse.from(service.upload(userId, file, retailer, purchaseDate, totalAmount, category));
    }

    @GetMapping
    public List<ReceiptResponse> list(@AuthenticationPrincipal UUID userId,
                                      @RequestParam(required = false) String q,
                                      @RequestParam(required = false) String category,
                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                      @RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "20") int size) {
        return service.search(userId, q, category, from, to, page, size).stream()
                .map(ReceiptResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    public ReceiptResponse get(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return ReceiptResponse.from(service.get(userId, id));
    }

    @GetMapping("/{id}/file")
    public ResponseEntity<InputStreamResource> file(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        Receipt receipt = service.get(userId, id);
        InputStreamResource body = new InputStreamResource(service.openFile(receipt));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(receipt.getContentType()))
                .contentLength(receipt.getSizeBytes())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(receipt.getOriginalFilename(), StandardCharsets.UTF_8).build().toString())
                .body(body);
    }

    @PostMapping("/{id}/extract")
    public ReceiptResponse extract(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return ReceiptResponse.from(service.reextract(userId, id));
    }

    @PutMapping("/{id}")
    public ReceiptResponse update(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                                  @Valid @RequestBody ReceiptUpdateRequest req) {
        return ReceiptResponse.from(service.update(userId, id, req));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        service.delete(userId, id);
    }
}
