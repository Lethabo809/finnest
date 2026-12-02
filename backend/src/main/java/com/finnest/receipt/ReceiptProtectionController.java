package com.finnest.receipt;

import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/receipts/{id}/protection")
public class ReceiptProtectionController {

    private final ReceiptService service;

    public ReceiptProtectionController(ReceiptService service) {
        this.service = service;
    }

    @PutMapping
    public ReceiptResponse save(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                                @RequestBody ProtectionRequest req) {
        return ReceiptResponse.from(service.setProtection(userId, id, req.warrantyExpiry(), req.returnDeadline()));
    }
}