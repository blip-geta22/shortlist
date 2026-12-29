package com.shortlist.api.web;

import com.shortlist.api.domain.UserAccount;
import com.shortlist.api.repository.UserAccountRepository;
import com.shortlist.api.web.dto.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.util.Locale;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final UserAccountRepository users;
    private final PasswordEncoder encoder;

    public AuthController(UserAccountRepository users, PasswordEncoder encoder) {
        this.users = users; this.encoder = encoder;
    }

    @PostMapping("/register")
    @Transactional
    public ResponseEntity<RegisterResponse> register(@Valid @RequestBody RegisterRequest req) {
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email)) {
            throw new ConflictException("email already registered");
        }
        UserAccount user = users.save(new UserAccount(
            UUID.randomUUID(), email, encoder.encode(req.password())));
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(new RegisterResponse(user.getId(), user.getEmail()));
    }
}
