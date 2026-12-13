package com.oceancode.coursereview;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static com.oceancode.coursereview.security.LoginAttemptLimiter.MAX_ATTEMPTS;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Attempt counts outlive the test rollback, so each test uses its own emails
class LoginLimitTests extends ApiTestBase {

    @Test
    void locksOnlyTheGuessedAccountEvenForTheRightPassword() throws Exception {
        register("guessed@cmail.carleton.ca");
        register("bystander@cmail.carleton.ca");

        failLogins("guessed@cmail.carleton.ca", MAX_ATTEMPTS);

        login("guessed@cmail.carleton.ca", "password1", 429);
        login("bystander@cmail.carleton.ca", "password1", 200);
    }

    @Test
    void successfulLoginClearsFailures() throws Exception {
        register("forgetful@cmail.carleton.ca");

        failLogins("forgetful@cmail.carleton.ca", MAX_ATTEMPTS - 1);
        login("forgetful@cmail.carleton.ca", "password1", 200);
        failLogins("forgetful@cmail.carleton.ca", MAX_ATTEMPTS - 1);
        login("forgetful@cmail.carleton.ca", "password1", 200);
    }

    private void failLogins(String email, int times) throws Exception {
        for (int i = 0; i < times; i++) {
            login(email, "wrong-password", 400);
        }
    }

    private void login(String email, String password, int expectedStatus) throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, password)))
                .andExpect(status().is(expectedStatus));
    }
}
