package com.shortlist.api.web;

import com.shortlist.api.service.AnalysisService;
import com.shortlist.api.service.CurrentUser;
import com.shortlist.api.service.ResultsService;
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
    private final ResultsService results;
    private final CurrentUser currentUser;

    public AnalysisController(AnalysisService service, ResultsService results,
                              CurrentUser currentUser) {
        this.service = service; this.results = results; this.currentUser = currentUser;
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

    @GetMapping("/analyses/{analysisId}")
    public AnalysisResponse analysis(Authentication auth, @PathVariable UUID analysisId) {
        return results.getAnalysis(currentUser.require(auth).getId(), analysisId);
    }

    @GetMapping("/analyses/{analysisId}/evidence")
    public EvidenceResponse evidence(Authentication auth, @PathVariable UUID analysisId) {
        return results.getEvidence(currentUser.require(auth).getId(), analysisId);
    }

    @PostMapping("/analyses/{analysisId}/corrections")
    public ResponseEntity<CorrectionResponse> correct(Authentication auth,
                                                      @PathVariable UUID analysisId,
                                                      @Valid @RequestBody CorrectionRequest req) {
        CorrectionResponse body = results.correct(
            currentUser.require(auth).getId(), analysisId, req);
        return ResponseEntity.status(body.duplicate() ? HttpStatus.OK : HttpStatus.ACCEPTED).body(body);
    }

    @PatchMapping("/postings/{postingId}/tracker")
    public TrackerResponse tracker(Authentication auth, @PathVariable UUID postingId,
                                   @Valid @RequestBody TrackerRequest req) {
        return results.setTracker(currentUser.require(auth).getId(), postingId, req);
    }

    @GetMapping("/dashboard")
    public DashboardResponse dashboard(Authentication auth) {
        return results.dashboard(currentUser.require(auth).getId());
    }
}
