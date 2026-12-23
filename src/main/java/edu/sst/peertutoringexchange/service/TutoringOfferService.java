package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.TutoringOfferCreateRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferPatchRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferResponse;
import edu.sst.peertutoringexchange.entity.TutoringOffer;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.repository.TutoringOfferRepository;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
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
public class TutoringOfferService {

    private final TutoringOfferRepository tutoringOfferRepository;
    private final TutorProfileRepository tutorProfileRepository;

    public TutoringOfferService(TutoringOfferRepository tutoringOfferRepository, TutorProfileRepository tutorProfileRepository) {
        this.tutoringOfferRepository = tutoringOfferRepository;
        this.tutorProfileRepository = tutorProfileRepository;
    }

    @Transactional
    public TutoringOfferResponse create(TutoringOfferCreateRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body must not be null");
        }

        String offerTitle = requireText(request.offerTitle(), "offerTitle", 150);
        String description = requireText(request.description(), "description", 1000);
        List<String> topicTags = normalizeTags(request.topicTags(), "topicTags");
        TutorProfile owner = getOwnerOrThrow(request.ownerId());

        TutoringOffer listing = new TutoringOffer(offerTitle, description, topicTags, owner);
        return toResponse(tutoringOfferRepository.saveAndFlush(listing));
    }

    public List<TutoringOfferResponse> findAll() {
        return tutoringOfferRepository.findAll().stream()
                .sorted(Comparator.comparing(TutoringOffer::getId))
                .map(this::toResponse)
                .toList();
    }

    public TutoringOfferResponse findById(Long id) {
        return toResponse(getListingOrThrow(id));
    }

    @Transactional
    public TutoringOfferResponse replace(Long id, TutoringOfferReplaceRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body must not be null");
        }

        TutoringOffer existing = getListingOrThrow(id);

        String offerTitle = requireText(request.offerTitle(), "offerTitle", 150);
        String description = requireText(request.description(), "description", 1000);
        List<String> topicTags = normalizeTags(request.topicTags(), "topicTags");
        TutorProfile owner = getOwnerOrThrow(request.ownerId());

        existing.setOfferTitle(offerTitle);
        existing.setDescription(description);
        existing.setTopicTags(topicTags);
        existing.setOwner(owner);

        return toResponse(tutoringOfferRepository.saveAndFlush(existing));
    }

    @Transactional
    public TutoringOfferResponse patch(Long id, TutoringOfferPatchRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body must not be null");
        }

        TutoringOffer existing = getListingOrThrow(id);

        if (request.isOfferTitlePresent()) {
            existing.setOfferTitle(requireText(request.getOfferTitle(), "offerTitle", 150));
        }

        if (request.isDescriptionPresent()) {
            existing.setDescription(requireText(request.getDescription(), "description", 1000));
        }

        if (request.isTopicTagsPresent()) {
            existing.setTopicTags(normalizeTags(request.getTopicTags(), "topicTags"));
        }

        if (request.isOwnerIdPresent()) {
            existing.setOwner(getOwnerOrThrow(request.getOwnerId()));
        }

        return toResponse(tutoringOfferRepository.saveAndFlush(existing));
    }

    public List<TutoringOfferResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Query parameter 'tag' must not be blank");
        }

        return tutoringOfferRepository.findDistinctByTag(tag.trim()).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<TutoringOfferResponse> findByOwnerId(Long ownerId) {
        if (ownerId == null || ownerId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ownerId must be a positive number");
        }
        if (!tutorProfileRepository.existsById(ownerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "TutorProfile not found with id: " + ownerId
            );
        }

        return tutoringOfferRepository.findByOwner_Id(ownerId).stream()
                .sorted(Comparator.comparing(TutoringOffer::getId))
                .map(this::toResponse)
                .toList();
    }

    private TutoringOffer getListingOrThrow(Long id) {
        return tutoringOfferRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "TutoringOffer not found with id: " + id
                ));
    }

    private TutorProfile getOwnerOrThrow(Long ownerId) {
        if (ownerId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ownerId must not be null");
        }
        if (ownerId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ownerId must be a positive number");
        }
        return tutorProfileRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "TutorProfile not found with id: " + ownerId
                ));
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

    private TutoringOfferResponse toResponse(TutoringOffer listing) {
        return new TutoringOfferResponse(
                listing.getId(),
                listing.getOfferTitle(),
                listing.getDescription(),
                List.copyOf(listing.getTopicTags()),
                listing.getOwner().getId()
        );
    }
}
