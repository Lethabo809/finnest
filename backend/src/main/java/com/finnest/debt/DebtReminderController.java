package com.finnest.debt;

import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reminders/debts")
public class DebtReminderController {

    private final DebtReminderService service;

    public DebtReminderController(DebtReminderService service) {
        this.service = service;
    }

    @GetMapping
    public List<DebtReminder> upcoming(@AuthenticationPrincipal UUID userId,
                                       @RequestParam(defaultValue = "30") int days) {
        return service.upcoming(userId, days);
    }
}
