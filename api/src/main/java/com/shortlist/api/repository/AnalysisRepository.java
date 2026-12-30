package com.shortlist.api.repository;

import com.shortlist.api.domain.Analysis;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface AnalysisRepository extends JpaRepository<Analysis, UUID> {
    Optional<Analysis> findByJobId(UUID jobId);
}
