package com.finnest.auth;

import com.finnest.user.UserRepository;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MeController {

    private final UserRepository users;

    public MeController(UserRepository users) {
        this.users = users;
    }

    @GetMapping("/api/me")
    public Map<String, Object> me(@AuthenticationPrincipal UUID userId) {
        var user = users.findById(userId).orElseThrow();
        return Map.of("id", user.getId(), "email", user.getEmail(), "fullName", user.getFullName());
    }
}
