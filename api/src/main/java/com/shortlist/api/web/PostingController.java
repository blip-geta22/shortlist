package com.shortlist.api.web;

import com.shortlist.api.service.CurrentUser;
import com.shortlist.api.service.PostingService;
import com.shortlist.api.web.dto.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/postings")
public class PostingController {
    private final PostingService service;
    private final CurrentUser currentUser;

    public PostingController(PostingService service, CurrentUser currentUser) {
        this.service = service; this.currentUser = currentUser;
    }

    @PostMapping
    public ResponseEntity<PostingResponse> create(Authentication auth,
                                                  @Valid @RequestBody PostingRequest req) {
        PostingResponse body = service.create(currentUser.require(auth).getId(), req);
        return ResponseEntity.status(body.duplicate() ? HttpStatus.OK : HttpStatus.CREATED).body(body);
    }

    @GetMapping
    public PageResponse<PostingSummary> list(Authentication auth,
                                             @RequestParam(required = false) String family,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        return service.listOwn(currentUser.require(auth).getId(), family, page, size);
    }

    @GetMapping("/{id}")
    public PostingResponse get(Authentication auth, @PathVariable UUID id) {
        return service.getOwn(currentUser.require(auth).getId(), id);
    }
}
