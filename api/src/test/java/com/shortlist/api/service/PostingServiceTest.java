package com.shortlist.api.service;

import com.shortlist.api.domain.Posting;
import com.shortlist.api.domain.PostingVersion;
import com.shortlist.api.repository.PostingRepository;
import com.shortlist.api.repository.PostingVersionRepository;
import com.shortlist.api.web.NotFoundException;
import com.shortlist.api.web.dto.PostingRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PostingServiceTest {
    @Mock PostingRepository postings;
    @Mock PostingVersionRepository versions;
    PostingService service;
    UUID owner = UUID.randomUUID();

    @BeforeEach void setUp() { service = new PostingService(postings, versions); }

    @Test void normalizeUnifiesLineEndingsAndTrims() {
        assertEquals("a\nb", PostingService.normalize("  a\r\nb \r\n"));
    }

    @Test void sameTextHashesTheSameAfterNormalization() {
        assertEquals(PostingService.sha256(PostingService.normalize("x\r\ny")),
                     PostingService.sha256(PostingService.normalize("x\ny")));
        assertEquals(64, PostingService.sha256("x").length());
    }

    @Test void duplicateTextIsNoOp() {
        Posting p = new Posting(UUID.randomUUID(), owner, "https://example.com/job", "T", "C", "swe");
        PostingVersion v = new PostingVersion(UUID.randomUUID(), p.getId(),
            PostingService.sha256("hello"), "hello", 1);
        when(postings.findFirstByOwnerIdAndSourceUrl(owner, "https://example.com/job"))
            .thenReturn(Optional.of(p));
        when(versions.findByPostingIdAndNormalizedTextHash(p.getId(), v.getNormalizedTextHash()))
            .thenReturn(Optional.of(v));
        when(versions.findByPostingIdOrderByVersionNoAsc(p.getId())).thenReturn(List.of(v));
        var resp = service.create(owner, new PostingRequest(
            "https://example.com/job", "T", "C", "swe", "hello"));
        assertTrue(resp.duplicate());
        assertEquals(1, resp.versionNo());
        verify(versions, never()).save(any());
    }

    @Test void revisedTextCreatesNextVersion() {
        Posting p = new Posting(UUID.randomUUID(), owner, "https://example.com/job", "T", "C", "swe");
        PostingVersion v1 = new PostingVersion(UUID.randomUUID(), p.getId(),
            PostingService.sha256("hello"), "hello", 1);
        when(postings.findFirstByOwnerIdAndSourceUrl(owner, "https://example.com/job"))
            .thenReturn(Optional.of(p));
        when(versions.findByPostingIdAndNormalizedTextHash(eq(p.getId()), anyString()))
            .thenReturn(Optional.empty());
        when(versions.findFirstByPostingIdOrderByVersionNoDesc(p.getId())).thenReturn(Optional.of(v1));
        when(versions.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(versions.findByPostingIdOrderByVersionNoAsc(p.getId())).thenReturn(List.of(v1));
        var resp = service.create(owner, new PostingRequest(
            "https://example.com/job", "T", "C", "swe", "hello revised"));
        assertFalse(resp.duplicate());
        assertEquals(2, resp.versionNo());
    }

    @Test void otherOwnersPostingReadsAsNotFound() {
        UUID id = UUID.randomUUID();
        when(postings.findByIdAndOwnerId(id, owner)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> service.getOwn(owner, id));
    }
}
