package edu.sst.peertutoringexchange;

import edu.sst.peertutoringexchange.repository.TutoringOfferRepository;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TutorProfileIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TutoringOfferRepository tutoringOfferRepository;

    @Autowired
    private TutorProfileRepository tutorProfileRepository;

    @BeforeEach
    void setUp() {
        tutoringOfferRepository.deleteAll();
        tutorProfileRepository.deleteAll();
    }

    @Test
    void createListGetSearchReplaceAndPatchWorkflow() throws Exception {
        // Empty list returns []
        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Create sample profile from assignment brief
        String createJson = """
                {
                  "tutorName": "Asha Rao",
                  "email": "asha@example.test",
                  "bio": "Teaches Java to beginners",
                  "subjectTags": ["java"]
                }
                """;

        MvcResult createdResult = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.tutorName").value("Asha Rao"))
                .andExpect(jsonPath("$.email").value("asha@example.test"))
                .andExpect(jsonPath("$.bio").value("Teaches Java to beginners"))
                .andExpect(jsonPath("$.subjectTags", contains("java")))
                .andReturn();

        JsonNode created = objectMapper.readTree(createdResult.getResponse().getContentAsString());
        long profileId = created.get("id").asLong();

        // Retrieve by ID and list all
        mockMvc.perform(get("/api/profiles/{id}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(profileId))
                .andExpect(jsonPath("$.email").value("asha@example.test"));

        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // Mixed-case exact tag search returns distinct match
        mockMvc.perform(get("/api/profiles/search").param("tag", "JaVa"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(profileId));

        // Partial tag must NOT match
        String partialTag = "ja";
        mockMvc.perform(get("/api/profiles/search").param("tag", partialTag))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Unknown tag returns empty array
        mockMvc.perform(get("/api/profiles/search").param("tag", "nonexistent-tag"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // PATCH single field preserves all other fields and generated ID
        String patchJson = """
                {
                  "bio": "Teaches core Java, OOP, and debugging to beginners"
                }
                """;
        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(profileId))
                .andExpect(jsonPath("$.tutorName").value("Asha Rao"))
                .andExpect(jsonPath("$.email").value("asha@example.test"))
                .andExpect(jsonPath("$.bio").value("Teaches core Java, OOP, and debugging to beginners"))
                .andExpect(jsonPath("$.subjectTags", contains("java")));

        // Empty PATCH preserves all fields
        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(profileId))
                .andExpect(jsonPath("$.bio").value("Teaches core Java, OOP, and debugging to beginners"));

        // PUT replaces full editable state (keeping same email allowed)
        String replaceJson = """
                {
                  "tutorName": "Asha Rao (CS Peer Mentor)",
                  "email": "ASHA@EXAMPLE.TEST",
                  "bio": "Mentors first-year students in Java and data structures",
                  "subjectTags": ["java", "oop"]
                }
                """;
        mockMvc.perform(put("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(replaceJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(profileId))
                .andExpect(jsonPath("$.tutorName").value("Asha Rao (CS Peer Mentor)"))
                .andExpect(jsonPath("$.email").value("asha@example.test"))
                .andExpect(jsonPath("$.bio").value("Mentors first-year students in Java and data structures"))
                .andExpect(jsonPath("$.subjectTags", contains("java", "oop")));
    }

    @Test
    void validationConflictsMissingRecordsAndExplicitNullPatch() throws Exception {
        String p1 = """
                {
                  "tutorName": "Asha Rao",
                  "email": "asha@example.test",
                  "bio": "Teaches Java to beginners",
                  "subjectTags": ["java"]
                }
                """;
        MvcResult first = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(p1))
                .andExpect(status().isCreated())
                .andReturn();
        long firstId = objectMapper.readTree(first.getResponse().getContentAsString()).get("id").asLong();

        // Duplicate email (case-insensitive) -> 409
        String duplicateEmail = """
                {
                  "tutorName": "Liam Brooks",
                  "email": "ASHA@EXAMPLE.TEST",
                  "bio": "Helps students with SQL queries and database modeling",
                  "subjectTags": ["sql", "databases"]
                }
                """;
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicateEmail))
                .andExpect(status().isConflict());

        // Second profile succeeds with unique email
        String p2 = """
                {
                  "tutorName": "Liam Brooks",
                  "email": "liam@example.test",
                  "bio": "Helps students with SQL queries and database modeling",
                  "subjectTags": ["sql", "databases"]
                }
                """;
        MvcResult second = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(p2))
                .andExpect(status().isCreated())
                .andReturn();
        long secondId = objectMapper.readTree(second.getResponse().getContentAsString()).get("id").asLong();

        // PATCH changing email to another profile's email -> 409
        mockMvc.perform(patch("/api/profiles/{id}", secondId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"ASHA@EXAMPLE.TEST\"}"))
                .andExpect(status().isConflict());

        // Explicit null in PATCH -> 400
        mockMvc.perform(patch("/api/profiles/{id}", firstId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tutorName\": null}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/profiles/{id}", firstId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subjectTags\": null}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/profiles/{id}", firstId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subjectTags\": [\"valid\", null]}"))
                .andExpect(status().isBadRequest());

        // Missing ID -> 404
        mockMvc.perform(get("/api/profiles/999999"))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/profiles/999999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bio\": \"updated\"}"))
                .andExpect(status().isNotFound());

        // Invalid input -> 400
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tutorName\": \"   \", \"email\": \"not-an-email\", \"bio\": \"desc\", \"subjectTags\": []}"))
                .andExpect(status().isBadRequest());

        // Blank tag search -> 400
        mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
                .andExpect(status().isBadRequest());

        // Non-numeric ID -> 400
        mockMvc.perform(get("/api/profiles/invalid-id"))
                .andExpect(status().isBadRequest());
    }
}
