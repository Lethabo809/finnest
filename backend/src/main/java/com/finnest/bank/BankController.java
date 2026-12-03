package com.finnest.bank;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/bank")
public class BankController {

    private final BankImportService service;

    public BankController(BankImportService service) {
        this.service = service;
    }

    @PostMapping(value = "/imports", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public BankImportResponse upload(@AuthenticationPrincipal UUID userId,
                                     @RequestParam("file") MultipartFile file,
                                     @RequestParam(required = false) String bank,
                                     @RequestParam(required = false) UUID accountId) {
        return service.importCsv(userId, file, bank, accountId);
    }

    @GetMapping("/imports")
    public List<BankImportResponse> imports(@AuthenticationPrincipal UUID userId) {
        return service.listImports(userId).stream()
                .map(i -> BankImportResponse.from(i, List.of())).toList();
    }

    @DeleteMapping("/imports/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteImport(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        service.deleteImport(userId, id);
    }

    @GetMapping("/transactions")
    public List<BankTransactionResponse> transactions(
            @AuthenticationPrincipal UUID userId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "200") int limit) {
        return service.listTransactions(userId, from, to, limit).stream()
                .map(BankTransactionResponse::from).toList();
    }
}
