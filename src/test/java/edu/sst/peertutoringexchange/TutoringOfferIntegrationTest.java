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
class TutoringOfferIntegrationTest {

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

    private long createProfile(String name, String email, String desc, String tagsJson) throws Exception {
        String body = """
                {
                  "tutorName": %s,
                  "email": %s,
                  "bio": %s,
                  "subjectTags": %s
                }
                """.formatted(objectMapper.writeValueAsString(name), objectMapper.writeValueAsString(email), objectMapper.writeValueAsString(desc), tagsJson);
        MvcResult result = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    void fullSampleWalkthroughAndCrudLifecycle() throws Exception {
        long owner1 = createProfile("Asha Rao", "asha@example.test", "Teaches Java to beginners", "[\"java\"]");
        long owner2 = createProfile("Liam Brooks", "liam@example.test", "Helps students with SQL queries and database modeling", "[\"sql\", \"databases\"]");

        // Existing owner with zero listings returns 200 and []
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", owner1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Create sample listing from assignment brief
        String createJson = """
                {
                  "offerTitle": "Java collections practice",
                  "description": "Beginner exercises on lists and maps",
                  "topicTags": ["collections"],
                  "ownerId": %d
                }
                """.formatted(owner1);

        MvcResult createdResult = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.offerTitle").value("Java collections practice"))
                .andExpect(jsonPath("$.description").value("Beginner exercises on lists and maps"))
                .andExpect(jsonPath("$.topicTags", contains("collections")))
                .andExpect(jsonPath("$.ownerId").value(owner1))
                .andReturn();

        long listingId = objectMapper.readTree(createdResult.getResponse().getContentAsString()).get("id").asLong();

        // Find all & find by ID
        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/listings/{id}", listingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(listingId))
                .andExpect(jsonPath("$.ownerId").value(owner1));

        // Mixed-case tag search
        mockMvc.perform(get("/api/listings/search").param("tag", "CoLlEcTiOnS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(listingId));

        // Empty tag search result
        mockMvc.perform(get("/api/listings/search").param("tag", "no-such-tag"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Lookup by owner returns listing for owner1 and empty array for owner2
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", owner1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(listingId));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", owner2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // PATCH updates only description, preserves title, tags, ownerId, and ID
        mockMvc.perform(patch("/api/listings/{id}", listingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\": \"Hands-on beginner exercises on List, Set, and Map\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(listingId))
                .andExpect(jsonPath("$.offerTitle").value("Java collections practice"))
                .andExpect(jsonPath("$.description").value("Hands-on beginner exercises on List, Set, and Map"))
                .andExpect(jsonPath("$.topicTags", contains("collections")))
                .andExpect(jsonPath("$.ownerId").value(owner1));

        // PUT replaces full state including moving owner to owner2
        String replaceJson = """
                {
                  "offerTitle": "Java collections and streams",
                  "description": "Guided exercises covering lists, maps, and basic streams",
                  "topicTags": ["collections", "streams"],
                  "ownerId": %d
                }
                """.formatted(owner2);
        mockMvc.perform(put("/api/listings/{id}", listingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(replaceJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(listingId))
                .andExpect(jsonPath("$.offerTitle").value("Java collections and streams"))
                .andExpect(jsonPath("$.description").value("Guided exercises covering lists, maps, and basic streams"))
                .andExpect(jsonPath("$.topicTags", contains("collections", "streams")))
                .andExpect(jsonPath("$.ownerId").value(owner2));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", owner1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", owner2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void errorCasesForMissingOwnerMissingListingAndInvalidInput() throws Exception {
        // Creating listing for unknown owner -> 404
        String badOwnerCreate = """
                {
                  "offerTitle": "Java collections practice",
                  "description": "Beginner exercises on lists and maps",
                  "topicTags": ["collections"],
                  "ownerId": 999999
                }
                """;
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badOwnerCreate))
                .andExpect(status().isNotFound());

        // Listing by unknown owner -> 404
        mockMvc.perform(get("/api/listings/by-owner/999999"))
                .andExpect(status().isNotFound());

        // Missing listing -> 404
        mockMvc.perform(get("/api/listings/999999"))
                .andExpect(status().isNotFound());

        long ownerId = createProfile("Asha Rao", "asha@example.test", "Teaches Java to beginners", "[\"java\"]");

        // Create valid listing
        String validCreate = """
                {
                  "offerTitle": "Java collections practice",
                  "description": "Beginner exercises on lists and maps",
                  "topicTags": ["collections"],
                  "ownerId": %d
                }
                """.formatted(ownerId);
        MvcResult created = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreate))
                .andExpect(status().isCreated())
                .andReturn();
        long listingId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        // Explicit null in PATCH -> 400
        mockMvc.perform(patch("/api/listings/{id}", listingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerId\": null}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/listings/{id}", listingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"offerTitle\": null}"))
                .andExpect(status().isBadRequest());

        // PATCH to non-existent owner -> 404
        mockMvc.perform(patch("/api/listings/{id}", listingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerId\": 999999}"))
                .andExpect(status().isNotFound());

        // Invalid input on POST -> 400
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "offerTitle": "",
                                  "description": "",
                                  "topicTags": [],
                                  "ownerId": %d
                                }
                                """.formatted(ownerId)))
                .andExpect(status().isBadRequest());

        // Blank search tag -> 400
        mockMvc.perform(get("/api/listings/search").param("tag", ""))
                .andExpect(status().isBadRequest());
    }
}
