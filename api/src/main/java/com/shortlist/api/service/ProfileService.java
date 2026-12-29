package com.shortlist.api.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shortlist.api.domain.*;
import com.shortlist.api.repository.*;
import com.shortlist.api.web.NotFoundException;
import com.shortlist.api.web.dto.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class ProfileService {
    private final ProfileRepository profiles;
    private final ProfileSnapshotRepository snapshots;
    private final ProfileSnapshotSkillRepository skills;
    private final ObjectMapper mapper = new ObjectMapper();

    public ProfileService(ProfileRepository profiles, ProfileSnapshotRepository snapshots,
                          ProfileSnapshotSkillRepository skills) {
        this.profiles = profiles; this.snapshots = snapshots; this.skills = skills;
    }

    @Transactional
    public ProfileResponse create(UUID userId, ProfileRequest req) {
        Profile profile = profiles.save(new Profile(UUID.randomUUID(), userId));
        ProfileSnapshot snap = writeSnapshot(profile.getId(), 1, req);
        return view(profile, snap);
    }

    @Transactional(readOnly = true)
    public ProfileResponse getOwn(UUID userId, UUID profileId) {
        Profile profile = own(userId, profileId);
        ProfileSnapshot snap = snapshots.findByProfileIdAndVersionNo(profileId, profile.getCurrentVersion())
            .orElseThrow(() -> new NotFoundException("profile version not found"));
        return view(profile, snap);
    }

    /** Update writes a new immutable snapshot and bumps the version; old snapshots are never modified. */
    @Transactional
    public ProfileResponse updateOwn(UUID userId, UUID profileId, ProfileRequest req) {
        Profile profile = own(userId, profileId);
        int next = profile.bumpVersion();
        profiles.save(profile);
        ProfileSnapshot snap = writeSnapshot(profileId, next, req);
        return view(profile, snap);
    }

    private Profile own(UUID userId, UUID profileId) {
        // Ownership is enforced in the query, so another user's profile reads as not found.
        return profiles.findByIdAndUserId(profileId, userId)
            .orElseThrow(() -> new NotFoundException("profile not found"));
    }

    private ProfileSnapshot writeSnapshot(UUID profileId, int version, ProfileRequest req) {
        List<String> fields = req.fields() == null ? List.of() : req.fields();
        String fieldsJson;
        try { fieldsJson = mapper.writeValueAsString(fields); }
        catch (JsonProcessingException e) { throw new IllegalArgumentException("fields not serializable", e); }
        ProfileSnapshot snap = snapshots.save(new ProfileSnapshot(
            UUID.randomUUID(), profileId, version, req.graduationMonth(),
            req.degreeLevel(), fieldsJson, req.authorizationCategory()));
        if (req.skills() != null) {
            // Skill keys are stored normalized so the worker can match them exactly.
            Map<String, String> byKey = new LinkedHashMap<>();
            for (SkillInput s : req.skills()) {
                byKey.put(s.skillKey().trim().toLowerCase(Locale.ROOT), s.proficiency());
            }
            byKey.forEach((k, v) -> skills.save(new ProfileSnapshotSkill(snap.getId(), k, v)));
        }
        return snap;
    }

    private ProfileResponse view(Profile profile, ProfileSnapshot snap) {
        List<String> fields;
        try { fields = mapper.readValue(snap.getFieldsJson(), new TypeReference<>() {}); }
        catch (JsonProcessingException e) { fields = List.of(); }
        List<SkillInput> skillViews = skills.findBySnapshotId(snap.getId()).stream()
            .map(s -> new SkillInput(s.getSkillKey(), s.getProficiency())).toList();
        return new ProfileResponse(profile.getId(), snap.getVersionNo(), snap.getGraduationMonth(),
            snap.getDegreeLevel(), fields, snap.getAuthorizationCategory(), skillViews);
    }
}
