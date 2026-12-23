package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.TutorProfileCreateRequest;
import edu.sst.peertutoringexchange.dto.TutorProfilePatchRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileResponse;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class TutorProfileService {

    private final TutorProfileRepository tutorProfileRepository;

    public TutorProfileService(TutorProfileRepository tutorProfileRepository) {
        this.tutorProfileRepository = tutorProfileRepository;
    }

    @Transactional
    public TutorProfileResponse create(TutorProfileCreateRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body must not be null");
        }

        String tutorName = requireText(request.tutorName(), "tutorName", 150);
        String email = normalizeAndCheckUniqueEmail(request.email(), null);
        String bio = requireText(request.bio(), "bio", 1000);
        List<String> subjectTags = normalizeTags(request.subjectTags(), "subjectTags");

        TutorProfile profile = new TutorProfile(tutorName, email, bio, subjectTags);
        return toResponse(saveHandlingConflict(profile, email));
    }

    public List<TutorProfileResponse> findAll() {
        return tutorProfileRepository.findAll().stream()
                .sorted(Comparator.comparing(TutorProfile::getId))
                .map(this::toResponse)
                .toList();
    }

    public TutorProfileResponse findById(Long id) {
        return toResponse(getProfileOrThrow(id));
    }

    @Transactional
    public TutorProfileResponse replace(Long id, TutorProfileReplaceRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body must not be null");
        }

        TutorProfile existing = getProfileOrThrow(id);

        String tutorName = requireText(request.tutorName(), "tutorName", 150);
        String email = normalizeAndCheckUniqueEmail(request.email(), existing.getId());
        String bio = requireText(request.bio(), "bio", 1000);
        List<String> subjectTags = normalizeTags(request.subjectTags(), "subjectTags");

        existing.setTutorName(tutorName);
        existing.setEmail(email);
        existing.setBio(bio);
        existing.setSubjectTags(subjectTags);

        return toResponse(saveHandlingConflict(existing, email));
    }

    @Transactional
    public TutorProfileResponse patch(Long id, TutorProfilePatchRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body must not be null");
        }

        TutorProfile existing = getProfileOrThrow(id);
        String updatedEmail = existing.getEmail();

        if (request.isTutorNamePresent()) {
            existing.setTutorName(requireText(request.getTutorName(), "tutorName", 150));
        }

        if (request.isEmailPresent()) {
            updatedEmail = normalizeAndCheckUniqueEmail(request.getEmail(), existing.getId());
            existing.setEmail(updatedEmail);
        }

        if (request.isBioPresent()) {
            existing.setBio(requireText(request.getBio(), "bio", 1000));
        }

        if (request.isSubjectTagsPresent()) {
            existing.setSubjectTags(normalizeTags(request.getSubjectTags(), "subjectTags"));
        }

        return toResponse(saveHandlingConflict(existing, updatedEmail));
    }

    public List<TutorProfileResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Query parameter 'tag' must not be blank");
        }

        return tutorProfileRepository.findDistinctByTag(tag.trim()).stream()
                .map(this::toResponse)
                .toList();
    }

    private TutorProfile saveHandlingConflict(TutorProfile entity, String email) {
        try {
            return tutorProfileRepository.saveAndFlush(entity);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A TutorProfile with contact email '" + email + "' already exists",
                    ex
            );
        }
    }

    private TutorProfile getProfileOrThrow(Long id) {
        return tutorProfileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "TutorProfile not found with id: " + id
                ));
    }

    private String normalizeAndCheckUniqueEmail(String rawEmail, Long currentProfileId) {
        String email = requireText(rawEmail, "email", 255).toLowerCase(Locale.ROOT);
        int atIndex = email.indexOf('@');
        if (atIndex <= 0 || atIndex != email.lastIndexOf('@') || atIndex == email.length() - 1 || email.contains(" ")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "email must be a valid email address");
        }

        tutorProfileRepository.findByEmailIgnoreCase(email).ifPresent(conflict -> {
            if (currentProfileId == null || !conflict.getId().equals(currentProfileId)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "A TutorProfile with contact email '" + email + "' already exists"
                );
            }
        });

        return email;
    }

    private String requireText(String value, String fieldName, int maxLength) {
        if (value == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " must not be null");
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " must not be blank");
        }
        if (trimmed.length() > maxLength) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    fieldName + " must not exceed " + maxLength + " characters"
            );
        }
        return trimmed;
    }

    private List<String> normalizeTags(List<String> tags, String fieldName) {
        if (tags == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " must not be null");
        }
        if (tags.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    fieldName + " must contain at least one tag"
            );
        }

        List<String> normalized = new ArrayList<>();
        Set<String> seenLower = new HashSet<>();
        for (String tag : tags) {
            String trimmed = requireText(tag, fieldName + " element", 100);
            String lowered = trimmed.toLowerCase(Locale.ROOT);
            if (seenLower.add(lowered)) {
                normalized.add(trimmed);
            }
        }
        return normalized;
    }

    private TutorProfileResponse toResponse(TutorProfile profile) {
        return new TutorProfileResponse(
                profile.getId(),
                profile.getTutorName(),
                profile.getEmail(),
                profile.getBio(),
                List.copyOf(profile.getSubjectTags())
        );
    }
}
