package com.oceancode.coursereview;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.oceancode.coursereview.repositories.CourseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AnonymousReviewTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CourseRepository courseRepository;

    private UUID courseId;
    private JsonNode author;
    private JsonNode otherUser;

    @BeforeEach
    void setUp() throws Exception {
        courseId = courseRepository.findAll(PageRequest.of(0, 1)).getContent().get(0).getId();
        author = register("author@cmail.carleton.ca");
        otherUser = register("other@cmail.carleton.ca");
    }

    @Test
    void hidesAnonymousAuthorFromLoggedOutVisitors() throws Exception {
        postReview(true);
        assertAuthorHidden(null);
    }

    @Test
    void hidesAnonymousAuthorFromOtherUsers() throws Exception {
        postReview(true);
        assertAuthorHidden(otherUser);
    }

    @Test
    void letsAuthorRecognizeTheirOwnAnonymousReview() throws Exception {
        postReview(true);
        JsonNode writtenBy = getReviews(author).get(0).get("writtenBy");
        assertThat(writtenBy.get("id")).isEqualTo(author.get("id"));
        assertThat(writtenBy.get("name").asText()).isEqualTo("Anonymous");
    }

    @Test
    void showsAuthorOfNamedReviews() throws Exception {
        postReview(false);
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

    private JsonNode register(String email) throws Exception {
        return send(post("/api/auth/register"), null, """
                {"name":"Test Student","email":"%s","password":"password1","program":"History","year":2}
                """.formatted(email));
    }

    private void postReview(boolean anonymous) throws Exception {
        send(post("/api/reviews/" + courseId), author, """
                {"content":"Good","rating":4,"difficulty":2,"workload":3,"anonymous":%s}
                """.formatted(anonymous));
    }

    private JsonNode getReviews(JsonNode viewer) throws Exception {
        return send(get("/api/reviews/" + courseId), viewer, null);
    }

    private JsonNode send(MockHttpServletRequestBuilder request, JsonNode user, String body) throws Exception {
        if (user != null) {
            request.header("Authorization", "Bearer " + user.get("token").asText());
        }
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        String response = mockMvc.perform(request)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response);
    }
}
