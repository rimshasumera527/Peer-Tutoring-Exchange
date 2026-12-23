package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record TutorProfileReplaceRequest(
        @NotBlank(message = "tutorName must not be blank")
        @Size(max = 150, message = "tutorName must not exceed 150 characters")
        String tutorName,

        @NotBlank(message = "email must not be blank")
        @Email(message = "email must be a valid email address")
        @Size(max = 255, message = "email must not exceed 255 characters")
        String email,

        @NotBlank(message = "bio must not be blank")
        @Size(max = 1000, message = "bio must not exceed 1000 characters")
        String bio,

        @NotNull(message = "subjectTags must not be null")
        @NotEmpty(message = "subjectTags must contain at least one tag")
        List<@NotBlank(message = "tag must not be blank") @Size(max = 100, message = "tag must not exceed 100 characters") String> subjectTags
) {
}
