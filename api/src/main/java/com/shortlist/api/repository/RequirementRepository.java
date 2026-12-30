package com.shortlist.api.repository;

import com.shortlist.api.domain.Requirement;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface RequirementRepository extends JpaRepository<Requirement, UUID> {
    List<Requirement> findByAnalysisId(UUID analysisId);
}
