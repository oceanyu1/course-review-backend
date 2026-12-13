package com.oceancode.coursereview;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AnonymousReviewTests extends ApiTestBase {

    private JsonNode author;
    private JsonNode otherUser;

    @BeforeEach
    void setUp() throws Exception {
        author = register("author@cmail.carleton.ca");
        otherUser = register("other@cmail.carleton.ca");
    }

    @Test
    void hidesAnonymousAuthorFromLoggedOutVisitors() throws Exception {
        postReview(author, true);
        assertAuthorHidden(null);
    }

    @Test
    void hidesAnonymousAuthorFromOtherUsers() throws Exception {
        postReview(author, true);
        assertAuthorHidden(otherUser);
    }

    @Test
    void letsAuthorRecognizeTheirOwnAnonymousReview() throws Exception {
        postReview(author, true);
        JsonNode writtenBy = getReviews(author).get(0).get("writtenBy");
        assertThat(writtenBy.get("id")).isEqualTo(author.get("id"));
        assertThat(writtenBy.get("name").asText()).isEqualTo("Anonymous");
    }

    @Test
    void showsAuthorOfNamedReviews() throws Exception {
        postReview(author, false);
        JsonNode writtenBy = getReviews(null).get(0).get("writtenBy");
        assertThat(writtenBy.get("id")).isEqualTo(author.get("id"));
        assertThat(writtenBy.get("name").asText()).isEqualTo("Test Student");
    }

    private void assertAuthorHidden(JsonNode viewer) throws Exception {
        JsonNode reviews = getReviews(viewer);
        assertThat(reviews).hasSize(1);
        assertThat(reviews.toString())
                .doesNotContain(author.get("id").asText())
                .doesNotContain("Test Student")
                .doesNotContain("author@");
    }
}
