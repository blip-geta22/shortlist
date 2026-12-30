package com.shortlist.api.repository;

import com.shortlist.api.domain.Posting;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PostingRepository extends JpaRepository<Posting, UUID> {
    Optional<Posting> findByIdAndOwnerId(UUID id, UUID ownerId);
    Optional<Posting> findFirstByOwnerIdAndSourceUrl(UUID ownerId, String sourceUrl);
    Page<Posting> findByOwnerId(UUID ownerId, Pageable pageable);
    List<Posting> findByOwnerId(UUID ownerId);
    Page<Posting> findByOwnerIdAndJobFamily(UUID ownerId, String jobFamily, Pageable pageable);
}
