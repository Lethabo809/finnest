package com.finnest.onboarding;

import java.util.Map;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/onboarding")
public class OnboardingCompletionController {

    private final OnboardingCompletionService service;

    public OnboardingCompletionController(OnboardingCompletionService service) {
        this.service = service;
    }

    @GetMapping("/completed")
    public Map<String, Boolean> completed(@AuthenticationPrincipal UUID userId) {
        return Map.of("completed", service.isCompleted(userId));
    }

    @GetMapping("/review")
    public ReviewView review(@AuthenticationPrincipal UUID userId) {
        return service.review(userId);
    }

    @PostMapping("/finish")
    public ReviewView finish(@AuthenticationPrincipal UUID userId) {
        return service.finish(userId);
    }
}
