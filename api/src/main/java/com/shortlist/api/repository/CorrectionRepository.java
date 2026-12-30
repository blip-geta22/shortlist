package com.shortlist.api.repository;

import com.shortlist.api.domain.Correction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface CorrectionRepository extends JpaRepository<Correction, UUID> {
}
