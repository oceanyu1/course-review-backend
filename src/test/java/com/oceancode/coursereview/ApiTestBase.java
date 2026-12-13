package com.oceancode.coursereview;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.oceancode.coursereview.domain.entities.User;
import com.oceancode.coursereview.repositories.CourseRepository;
import com.oceancode.coursereview.repositories.UserRepository;
import com.oceancode.coursereview.services.EmailSender;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Helpers for calling the API as different users. Each test is rolled back.
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
abstract class ApiTestBase {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected CourseRepository courseRepository;

    @Autowired
    protected UserRepository userRepository;

    @MockitoBean
    protected EmailSender emailSender;

    protected UUID courseId;

    @BeforeEach
    void pickCourse() {
        courseId = courseRepository.findAll(PageRequest.of(0, 1)).getContent().get(0).getId();
    }

    /** Registers a user whose email is already verified. */
    protected JsonNode register(String email) throws Exception {
        JsonNode response = registerUnverified(email);
        User user = userRepository.findByEmail(email).orElseThrow();
        user.setEmailVerifiedAt(Instant.now());
        userRepository.save(user);
        return response;
    }

    protected JsonNode registerUnverified(String email) throws Exception {
        return send(post("/api/auth/register"), null, """
                {"name":"Test Student","email":"%s","password":"password1","program":"History","year":2}
                """.formatted(email));
    }

    protected void postReview(JsonNode author, boolean anonymous) throws Exception {
        send(post("/api/reviews/" + courseId), author, """
                {"content":"Good","rating":4,"difficulty":2,"workload":3,"anonymous":%s}
                """.formatted(anonymous));
    }

    protected JsonNode getReviews(JsonNode viewer) throws Exception {
        return send(get("/api/reviews/" + courseId), viewer, null);
    }

    protected JsonNode send(MockHttpServletRequestBuilder request, JsonNode user, String body) throws Exception {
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
