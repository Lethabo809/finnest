package com.finnest.match;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/matches")
public class MatchController {

    private final MatchService service;

    public MatchController(MatchService service) {
        this.service = service;
    }

    @GetMapping("/suggestions")
    public List<MatchService.Suggestion> suggestions(@AuthenticationPrincipal UUID userId) {
        return service.suggestions(userId);
    }

    @GetMapping("/links")
    public List<MatchService.Link> links(@AuthenticationPrincipal UUID userId) {
        return service.links(userId);
    }

    @PostMapping("/receipts/{receiptId}/link")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void link(@AuthenticationPrincipal UUID userId, @PathVariable UUID receiptId,
                     @RequestBody Map<String, UUID> body) {
        UUID transactionId = body.get("transactionId");
        if (transactionId == null) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST, "transactionId required");
        }
        service.link(userId, receiptId, transactionId);
    }

    @DeleteMapping("/receipts/{receiptId}/link")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlink(@AuthenticationPrincipal UUID userId, @PathVariable UUID receiptId) {
        service.unlink(userId, receiptId);
    }
}
