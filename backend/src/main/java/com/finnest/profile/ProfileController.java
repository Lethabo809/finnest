package com.finnest.profile;

import jakarta.validation.Valid;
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
@RequestMapping("/api/profile")
public class ProfileController {

    private final ProfileService service;

    public ProfileController(ProfileService service) {
        this.service = service;
    }

    @GetMapping
    public ProfileView view(@AuthenticationPrincipal UUID userId) {
        return service.view(userId);
    }

    @PutMapping("/items/{key}")
    public ProfileView save(@AuthenticationPrincipal UUID userId, @PathVariable String key,
                            @Valid @RequestBody ProfileItemRequest req) {
        return service.save(userId, key, req);
    }

    @PostMapping("/items/custom")
    @ResponseStatus(HttpStatus.CREATED)
    public ProfileView addCustom(@AuthenticationPrincipal UUID userId,
                                 @Valid @RequestBody CustomItemRequest req) {
        return service.addCustom(userId, req);
    }

    @DeleteMapping("/items/{key}")
    public ProfileView clear(@AuthenticationPrincipal UUID userId, @PathVariable String key) {
        return service.clear(userId, key);
    }
}
