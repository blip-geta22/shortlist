package com.shortlist.api.repository;

import com.shortlist.api.domain.PostingVersion;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PostingVersionRepository extends JpaRepository<PostingVersion, UUID> {
    Optional<PostingVersion> findByPostingIdAndNormalizedTextHash(UUID postingId, String hash);
    List<PostingVersion> findByPostingIdOrderByVersionNoAsc(UUID postingId);
    Optional<PostingVersion> findFirstByPostingIdOrderByVersionNoDesc(UUID postingId);
    List<PostingVersion> findByPostingIdIn(java.util.Collection<UUID> postingIds);
}
