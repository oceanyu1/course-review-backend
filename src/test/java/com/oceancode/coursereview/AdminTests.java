package com.oceancode.coursereview;

import com.fasterxml.jackson.databind.JsonNode;
import com.oceancode.coursereview.domain.entities.Role;
import com.oceancode.coursereview.domain.entities.User;
import com.oceancode.coursereview.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AdminTests extends ApiTestBase {

    @Autowired
    private UserRepository userRepository;

    private JsonNode admin;
    private JsonNode author;

    @BeforeEach
    void setUp() throws Exception {
        admin = register("admin@cmail.carleton.ca");
        author = register("author@cmail.carleton.ca");
        User user = userRepository.findByEmail("admin@cmail.carleton.ca").orElseThrow();
        user.setRole(Role.ADMIN);
        userRepository.save(user);
    }

    @Test
    void blocksEveryoneExceptAdmins() throws Exception {
        postReview(author, true);
        String reviewId = getReviews(null).get(0).get("id").asText();

        for (String path : new String[]{"/api/admin/reviews", "/api/admin/removed-reviews"}) {
            mockMvc.perform(get(path)).andExpect(status().isForbidden());
            mockMvc.perform(get(path).header("Authorization", bearer(author))).andExpect(status().isForbidden());
        }
        mockMvc.perform(post(removePath(reviewId)).header("Authorization", bearer(author))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"x\"}"))
                .andExpect(status().isForbidden());
        assertThat(getReviews(null)).hasSize(1);
    }

    @Test
    void cannotRegisterAsAdmin() throws Exception {
        JsonNode user = send(post("/api/auth/register"), null, """
                {"name":"Sneaky","email":"sneaky@cmail.carleton.ca","password":"password1","role":"ADMIN"}
                """);
        assertThat(user.get("role").asText()).isEqualTo("USER");
    }

    @Test
    void showsRealAuthorOfAnonymousReviews() throws Exception {
        postReview(author, true);
        JsonNode review = search("").get("content").get(0);
        assertThat(review.get("authorEmail").asText()).isEqualTo("author@cmail.carleton.ca");
        assertThat(review.get("anonymous").asBoolean()).isTrue();
    }

    @Test
    void searchesByContentAuthorAndCourseCode() throws Exception {
        postReview(author, false);
        String courseCode = search("").get("content").get(0).get("courseCode").asText();

        for (String query : new String[]{"GOOD", "author@", "test stud", courseCode.toLowerCase()}) {
            assertThat(search(query).get("totalElements").asInt()).as(query).isEqualTo(1);
        }
        assertThat(search("no such review").get("totalElements").asInt()).isZero();
    }

    @Test
    void removingReviewKeepsRecordAndUpdatesAverage() throws Exception {
        postReview(author, true);
        String reviewId = getReviews(null).get(0).get("id").asText();
        assertThat(averageRating()).isEqualTo(4.0);

        remove(reviewId, "{\"reason\":\"Names a professor\"}", 204);

        assertThat(getReviews(null)).isEmpty();
        assertThat(averageRating()).isZero();
        JsonNode record = send(get("/api/admin/removed-reviews"), admin, null).get("content").get(0);
        assertThat(record.get("content").asText()).isEqualTo("Good");
        assertThat(record.get("reason").asText()).isEqualTo("Names a professor");
        assertThat(record.get("authorEmail").asText()).isEqualTo("author@cmail.carleton.ca");
        assertThat(record.get("removedBy").asText()).isEqualTo("admin@cmail.carleton.ca");
    }

    @Test
    void rejectsMissingReasonAndUnknownReview() throws Exception {
        postReview(author, false);
        remove(getReviews(null).get(0).get("id").asText(), "{\"reason\":\" \"}", 400);
        remove(UUID.randomUUID().toString(), "{\"reason\":\"x\"}", 404);
        assertThat(getReviews(null)).hasSize(1);
    }

    private JsonNode search(String query) throws Exception {
        return send(get("/api/admin/reviews").param("query", query), admin, null);
    }

    private void remove(String reviewId, String body, int expectedStatus) throws Exception {
        mockMvc.perform(post(removePath(reviewId)).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is(expectedStatus));
    }

    private double averageRating() throws Exception {
        return send(get("/api/courses/" + courseId), null, null).get("averageRating").asDouble();
    }

    private static String removePath(String reviewId) {
        return "/api/admin/reviews/" + reviewId + "/remove";
    }

    private static String bearer(JsonNode user) {
        return "Bearer " + user.get("token").asText();
    }
}
