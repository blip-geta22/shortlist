package com.shortlist.api.service;

import com.shortlist.api.domain.Posting;
import com.shortlist.api.domain.PostingVersion;
import com.shortlist.api.repository.PostingRepository;
import com.shortlist.api.repository.PostingVersionRepository;
import com.shortlist.api.web.NotFoundException;
import com.shortlist.api.web.dto.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
public class PostingService {
    private final PostingRepository postings;
    private final PostingVersionRepository versions;

    public PostingService(PostingRepository postings, PostingVersionRepository versions) {
        this.postings = postings; this.versions = versions;
    }

    /** Normalize line endings and trim, per the build spec, before hashing. */
    public static String normalize(String text) {
        return text.replace("\r\n", "\n").replace("\r", "\n").trim();
    }

    public static String sha256(String text) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    /**
     * Paste a posting. Same owner, same source URL, same normalized text is a
     * no-op that returns the existing version with duplicate=true. Revised text
     * on the same posting creates a new version. Posting and version rows are
     * written in one transaction.
     */
    @Transactional
    public PostingResponse create(UUID ownerId, PostingRequest req) {
        String normalized = normalize(req.sourceText());
        String hash = sha256(normalized);
        Posting posting = postings.findFirstByOwnerIdAndSourceUrl(ownerId, req.sourceUrl()).orElse(null);
        if (posting == null) {
            posting = postings.save(new Posting(UUID.randomUUID(), ownerId, req.sourceUrl(),
                req.title(), req.company(), req.jobFamily()));
            PostingVersion v = versions.save(new PostingVersion(
                UUID.randomUUID(), posting.getId(), hash, normalized, 1));
            return view(posting, v, false);
        }
        var existing = versions.findByPostingIdAndNormalizedTextHash(posting.getId(), hash);
        if (existing.isPresent()) {
            return view(posting, existing.get(), true);
        }
        int next = versions.findFirstByPostingIdOrderByVersionNoDesc(posting.getId())
            .map(v -> v.getVersionNo() + 1).orElse(1);
        PostingVersion v = versions.save(new PostingVersion(
            UUID.randomUUID(), posting.getId(), hash, normalized, next));
        return view(posting, v, false);
    }

    @Transactional(readOnly = true)
    public PageResponse<PostingSummary> listOwn(UUID ownerId, String family, int page, int size) {
        var pageable = PageRequest.of(page, Math.min(Math.max(size, 1), 100),
            Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Posting> result = (family == null || family.isBlank())
            ? postings.findByOwnerId(ownerId, pageable)
            : postings.findByOwnerIdAndJobFamily(ownerId, family, pageable);
        List<PostingSummary> items = result.getContent().stream()
            .map(p -> new PostingSummary(p.getId(), p.getSourceUrl(), p.getTitle(),
                p.getCompany(), p.getJobFamily(), p.getCreatedAt())).toList();
        return new PageResponse<>(items, result.getNumber(), result.getSize(),
            result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public PostingResponse getOwn(UUID ownerId, UUID postingId) {
        Posting posting = postings.findByIdAndOwnerId(postingId, ownerId)
            .orElseThrow(() -> new NotFoundException("posting not found"));
        PostingVersion latest = versions.findFirstByPostingIdOrderByVersionNoDesc(postingId)
            .orElseThrow(() -> new NotFoundException("posting version not found"));
        return view(posting, latest, false);
    }

    private PostingResponse view(Posting p, PostingVersion v, boolean duplicate) {
        List<PostingVersionView> all = versions.findByPostingIdOrderByVersionNoAsc(p.getId()).stream()
            .map(x -> new PostingVersionView(x.getId(), x.getVersionNo(),
                x.getNormalizedTextHash(), x.getCapturedAt())).toList();
        return new PostingResponse(p.getId(), p.getSourceUrl(), p.getTitle(), p.getCompany(),
            p.getJobFamily(), v.getId(), v.getVersionNo(), duplicate, all);
    }
}
