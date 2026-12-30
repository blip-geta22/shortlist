package com.shortlist.api.repository;

import com.shortlist.api.domain.Decision;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface DecisionRepository extends JpaRepository<Decision, UUID> {
    List<Decision> findByAnalysisId(UUID analysisId);
    long countByAnalysisIdInAndStatus(java.util.Collection<UUID> analysisIds, String status);
}
