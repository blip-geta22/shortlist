package com.shortlist.api.web;

import com.shortlist.api.service.AnalysisService;
import com.shortlist.api.service.CurrentUser;
import com.shortlist.api.web.analysisdto.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class AnalysisController {
    private final AnalysisService service;
    private final CurrentUser currentUser;

    public AnalysisController(AnalysisService service, CurrentUser currentUser) {
        this.service = service; this.currentUser = currentUser;
    }

    @PostMapping("/postings/{postingId}/analyses")
    public ResponseEntity<JobResponse> enqueue(Authentication auth,
                                               @PathVariable UUID postingId,
                                               @Valid @RequestBody AnalysisRequest req) {
        JobResponse body = service.enqueue(currentUser.require(auth).getId(), postingId, req);
        return ResponseEntity.status(body.duplicate() ? HttpStatus.OK : HttpStatus.ACCEPTED).body(body);
    }

    @GetMapping("/jobs/{jobId}")
    public JobResponse job(Authentication auth, @PathVariable UUID jobId) {
        return service.getJob(currentUser.require(auth).getId(), jobId);
    }
}
