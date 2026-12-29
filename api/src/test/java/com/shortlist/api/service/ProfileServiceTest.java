package com.shortlist.api.service;

import com.shortlist.api.domain.Profile;
import com.shortlist.api.domain.ProfileSnapshot;
import com.shortlist.api.repository.*;
import com.shortlist.api.web.NotFoundException;
import com.shortlist.api.web.dto.ProfileRequest;
import com.shortlist.api.web.dto.SkillInput;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProfileServiceTest {
    @Mock ProfileRepository profiles;
    @Mock ProfileSnapshotRepository snapshots;
    @Mock ProfileSnapshotSkillRepository skills;
    ProfileService service;
    UUID user = UUID.randomUUID();
    ProfileRequest req = new ProfileRequest("2030-05", "BACHELOR",
        List.of("Computer Science", "Physics"), "F1",
        List.of(new SkillInput(" Python ", "intermediate"), new SkillInput("python", "advanced")));

    @BeforeEach void setUp() { service = new ProfileService(profiles, snapshots, skills); }

    @Test void createWritesSnapshotAndNormalizesSkillKeys() {
        when(profiles.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(snapshots.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(skills.findBySnapshotId(any())).thenReturn(List.of());
        var resp = service.create(user, req);
        assertEquals(1, resp.version());
        assertEquals("2030-05", resp.graduationMonth());
        // Duplicate skill keys collapse to one normalized row.
        verify(skills, times(1)).save(argThat(s -> s.getSkillKey().equals("python")));
    }

    @Test void updateBumpsVersionWithNewSnapshot() {
        Profile p = new Profile(UUID.randomUUID(), user);
        when(profiles.findByIdAndUserId(p.getId(), user)).thenReturn(Optional.of(p));
        when(profiles.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(snapshots.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(skills.findBySnapshotId(any())).thenReturn(List.of());
        var resp = service.updateOwn(user, p.getId(), req);
        assertEquals(2, resp.version());
        verify(snapshots).save(argThat((ProfileSnapshot s) -> s.getVersionNo() == 2));
    }

    @Test void otherUsersProfileReadsAsNotFound() {
        UUID id = UUID.randomUUID();
        when(profiles.findByIdAndUserId(id, user)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> service.getOwn(user, id));
    }
}
