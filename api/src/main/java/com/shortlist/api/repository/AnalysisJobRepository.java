package com.shortlist.api.repository;

import com.shortlist.api.domain.AnalysisJob;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AnalysisJobRepository extends JpaRepository<AnalysisJob, UUID> {
    Optional<AnalysisJob> findByIdempotencyKey(String idempotencyKey);
    List<AnalysisJob> findByPostingVersionIdIn(Collection<UUID> postingVersionIds);
}
