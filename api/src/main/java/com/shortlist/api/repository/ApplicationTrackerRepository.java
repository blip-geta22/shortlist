package com.shortlist.api.repository;

import com.shortlist.api.domain.ApplicationTracker;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApplicationTrackerRepository extends JpaRepository<ApplicationTracker, UUID> {
    Optional<ApplicationTracker> findByUserIdAndPostingId(UUID userId, UUID postingId);
    List<ApplicationTracker> findByUserId(UUID userId);
}
