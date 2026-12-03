package com.finnest.onboarding;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/onboarding/accounts")
public class ShortHistoryController {

    public record ShortHistoryRequest(boolean shortHistory) {
    }

    private final OnboardingService service;

    public ShortHistoryController(OnboardingService service) {
        this.service = service;
    }

    @PatchMapping("/{accountId}/short-history")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void set(@AuthenticationPrincipal UUID userId, @PathVariable UUID accountId,
            @RequestBody ShortHistoryRequest body) {
        service.setShortHistory(userId, accountId, body.shortHistory());
    }
}
