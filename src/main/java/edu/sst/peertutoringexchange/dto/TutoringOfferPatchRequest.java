package edu.sst.peertutoringexchange.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;

import java.util.List;

/**
 * Partial update DTO for TutoringOffer.
 * Tracks whether each JSON field was explicitly provided so omitted fields are preserved,
 * while explicit null values are detected and rejected with 400 Bad Request in the service layer.
 */
public class TutoringOfferPatchRequest {

    private String offerTitle;
    private boolean offerTitlePresent;

    private String description;
    private boolean descriptionPresent;

    private List<String> topicTags;
    private boolean topicTagsPresent;

    private Long ownerId;
    private boolean ownerIdPresent;

    public TutoringOfferPatchRequest() {
    }

    public String getOfferTitle() {
        return offerTitle;
    }

    public boolean isOfferTitlePresent() {
        return offerTitlePresent;
    }

    @JsonSetter(value = "offerTitle", nulls = Nulls.SET)
    public void setOfferTitle(String offerTitle) {
        this.offerTitle = offerTitle;
        this.offerTitlePresent = true;
    }

    public String getDescription() {
        return description;
    }

    public boolean isDescriptionPresent() {
        return descriptionPresent;
    }

    @JsonSetter(value = "description", nulls = Nulls.SET)
    public void setDescription(String description) {
        this.description = description;
        this.descriptionPresent = true;
    }

    public List<String> getTopicTags() {
        return topicTags;
    }

    public boolean isTopicTagsPresent() {
        return topicTagsPresent;
    }

    @JsonSetter(value = "topicTags", nulls = Nulls.SET)
    public void setTopicTags(List<String> topicTags) {
        this.topicTags = topicTags;
        this.topicTagsPresent = true;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public boolean isOwnerIdPresent() {
        return ownerIdPresent;
    }

    @JsonSetter(value = "ownerId", nulls = Nulls.SET)
    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
        this.ownerIdPresent = true;
    }
}
