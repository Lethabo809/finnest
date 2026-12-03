package com.finnest.onboarding;

import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/onboarding")
public class OnboardingController {

    private final OnboardingService service;

    public OnboardingController(OnboardingService service) {
        this.service = service;
    }

    @GetMapping
    public OnboardingStatus status(@AuthenticationPrincipal UUID userId) {
        return service.status(userId);
    }

    @PutMapping("/account-count")
    public OnboardingStatus setAccountCount(@AuthenticationPrincipal UUID userId,
                                            @Valid @RequestBody AccountCountRequest req) {
        service.setAccountCount(userId, req.count());
        return service.status(userId);
    }

    @PutMapping("/imports/{importId}/account")
    public OnboardingStatus assignImport(@AuthenticationPrincipal UUID userId,
                                         @PathVariable UUID importId,
                                         @Valid @RequestBody AssignImportRequest req) {
        service.assignImport(userId, importId, req.accountId());
        return service.status(userId);
    }
}
