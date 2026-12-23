package edu.sst.peertutoringexchange.dto;

import java.util.List;

public record TutoringOfferResponse(
        Long id,
        String offerTitle,
        String description,
        List<String> topicTags,
        Long ownerId
) {
}
