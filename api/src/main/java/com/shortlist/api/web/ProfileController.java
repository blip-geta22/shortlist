package com.shortlist.api.web;

import com.shortlist.api.service.CurrentUser;
import com.shortlist.api.service.ProfileService;
import com.shortlist.api.web.dto.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/profiles")
public class ProfileController {
    private final ProfileService service;
    private final CurrentUser currentUser;

    public ProfileController(ProfileService service, CurrentUser currentUser) {
        this.service = service; this.currentUser = currentUser;
    }

    @PostMapping
    public ResponseEntity<ProfileResponse> create(Authentication auth,
                                                  @Valid @RequestBody ProfileRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(service.create(currentUser.require(auth).getId(), req));
    }

    @GetMapping("/{id}")
    public ProfileResponse get(Authentication auth, @PathVariable UUID id) {
        return service.getOwn(currentUser.require(auth).getId(), id);
    }

    @PatchMapping("/{id}")
    public ProfileResponse update(Authentication auth, @PathVariable UUID id,
                                  @Valid @RequestBody ProfileRequest req) {
        return service.updateOwn(currentUser.require(auth).getId(), id, req);
    }
}
