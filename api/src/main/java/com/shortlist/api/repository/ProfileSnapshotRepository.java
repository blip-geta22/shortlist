package com.shortlist.api.repository;

import com.shortlist.api.domain.ProfileSnapshot;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProfileSnapshotRepository extends JpaRepository<ProfileSnapshot, UUID> {
    Optional<ProfileSnapshot> findByProfileIdAndVersionNo(UUID profileId, int versionNo);
}
