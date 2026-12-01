package com.finnest.subscription;

import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reminders")
public class ReminderController {

    private final SubscriptionService service;

    public ReminderController(SubscriptionService service) {
        this.service = service;
    }

    @GetMapping
    public List<Reminder> upcoming(@AuthenticationPrincipal UUID userId,
                                   @RequestParam(defaultValue = "7") int days) {
        return service.reminders(userId, days);
    }
}
