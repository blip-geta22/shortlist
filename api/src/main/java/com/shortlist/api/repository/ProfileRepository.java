package com.shortlist.api.repository;

import com.shortlist.api.domain.Profile;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProfileRepository extends JpaRepository<Profile, UUID> {
    Optional<Profile> findByIdAndUserId(UUID id, UUID userId);
}
