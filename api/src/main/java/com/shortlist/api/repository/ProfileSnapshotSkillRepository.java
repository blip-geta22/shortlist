package com.shortlist.api.repository;

import com.shortlist.api.domain.ProfileSnapshotSkill;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProfileSnapshotSkillRepository extends JpaRepository<ProfileSnapshotSkill, ProfileSnapshotSkill.Key> {
    List<ProfileSnapshotSkill> findBySnapshotId(UUID snapshotId);
}
