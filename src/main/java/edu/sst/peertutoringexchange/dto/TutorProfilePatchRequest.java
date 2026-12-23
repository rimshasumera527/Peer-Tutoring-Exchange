package edu.sst.peertutoringexchange.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;

import java.util.List;

/**
 * Partial update DTO for TutorProfile.
 * Tracks whether each JSON field was explicitly provided so omitted fields are preserved,
 * while explicit null values are detected and rejected with 400 Bad Request in the service layer.
 */
public class TutorProfilePatchRequest {

    private String tutorName;
    private boolean tutorNamePresent;

    private String email;
    private boolean emailPresent;

    private String bio;
    private boolean bioPresent;

    private List<String> subjectTags;
    private boolean subjectTagsPresent;

    public TutorProfilePatchRequest() {
    }

    public String getTutorName() {
        return tutorName;
    }

    public boolean isTutorNamePresent() {
        return tutorNamePresent;
    }

    @JsonSetter(value = "tutorName", nulls = Nulls.SET)
    public void setTutorName(String tutorName) {
        this.tutorName = tutorName;
        this.tutorNamePresent = true;
    }

    public String getEmail() {
        return email;
    }

    public boolean isEmailPresent() {
        return emailPresent;
    }

    @JsonSetter(value = "email", nulls = Nulls.SET)
    public void setEmail(String email) {
        this.email = email;
        this.emailPresent = true;
    }

    public String getBio() {
        return bio;
    }

    public boolean isBioPresent() {
        return bioPresent;
    }

    @JsonSetter(value = "bio", nulls = Nulls.SET)
    public void setBio(String bio) {
        this.bio = bio;
        this.bioPresent = true;
    }

    public List<String> getSubjectTags() {
        return subjectTags;
    }

    public boolean isSubjectTagsPresent() {
        return subjectTagsPresent;
    }

    @JsonSetter(value = "subjectTags", nulls = Nulls.SET)
    public void setSubjectTags(List<String> subjectTags) {
        this.subjectTags = subjectTags;
        this.subjectTagsPresent = true;
    }
}
