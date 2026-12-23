package edu.sst.peertutoringexchange.dto;

import java.util.List;

public record TutorProfileResponse(
        Long id,
        String tutorName,
        String email,
        String bio,
        List<String> subjectTags
) {
}
