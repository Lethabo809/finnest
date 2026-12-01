package com.finnest.subscription;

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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/subscriptions")
public class SubscriptionController {

    private final SubscriptionService service;

    public SubscriptionController(SubscriptionService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SubscriptionResponse create(@AuthenticationPrincipal UUID userId,
                                       @Valid @RequestBody SubscriptionRequest req) {
        return SubscriptionResponse.from(service.create(userId, req));
    }

    @GetMapping
    public List<SubscriptionResponse> list(@AuthenticationPrincipal UUID userId,
                                           @RequestParam(required = false) SubscriptionStatus status) {
        return service.list(userId, status).stream().map(SubscriptionResponse::from).toList();
    }

    @GetMapping("/summary")
    public List<CurrencyTotal> summary(@AuthenticationPrincipal UUID userId) {
        return service.summary(userId);
    }

    @GetMapping("/{id}")
    public SubscriptionResponse get(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return SubscriptionResponse.from(service.get(userId, id));
    }

    @PutMapping("/{id}")
    public SubscriptionResponse update(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                                       @Valid @RequestBody SubscriptionRequest req) {
        return SubscriptionResponse.from(service.update(userId, id, req));
    }

    @PostMapping("/{id}/cancel")
    public SubscriptionResponse cancel(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                                       @Valid @RequestBody(required = false) CancelRequest req) {
        return SubscriptionResponse.from(service.cancel(userId, id, req));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        service.delete(userId, id);
    }
}
