package com.finnest.debt;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/debts")
public class DebtController {

    private final DebtService service;

    public DebtController(DebtService service) {
        this.service = service;
    }

    @GetMapping
    public List<DebtResponse> list(@AuthenticationPrincipal UUID userId) {
        return service.list(userId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DebtResponse create(@AuthenticationPrincipal UUID userId, @Valid @RequestBody DebtRequest req) {
        return service.create(userId, req);
    }

    @PutMapping("/{id}")
    public DebtResponse update(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                               @Valid @RequestBody DebtRequest req) {
        return service.update(userId, id, req);
    }

    @PostMapping("/{id}/payments")
    public DebtResponse addPayment(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                                   @Valid @RequestBody PaymentRequest req) {
        return service.addPayment(userId, id, req);
    }

    @DeleteMapping("/{id}/payments/{paymentId}")
    public DebtResponse deletePayment(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                                      @PathVariable UUID paymentId) {
        return service.deletePayment(userId, id, paymentId);
    }

    @PostMapping("/{id}/settle")
    public DebtResponse settle(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return service.settle(userId, id);
    }

    @PostMapping("/{id}/reopen")
    public DebtResponse reopen(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return service.reopen(userId, id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        service.delete(userId, id);
    }
}
