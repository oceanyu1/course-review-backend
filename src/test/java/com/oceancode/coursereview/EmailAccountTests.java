package com.oceancode.coursereview;

import com.fasterxml.jackson.databind.JsonNode;
import com.oceancode.coursereview.domain.entities.EmailToken;
import com.oceancode.coursereview.domain.entities.User;
import com.oceancode.coursereview.repositories.EmailTokenRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Duration;
import java.time.Instant;

import static com.oceancode.coursereview.security.EmailSendLimiter.MAX_EMAILS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Email limits outlive the test rollback, so each test uses its own address
class EmailAccountTests extends ApiTestBase {

    @Autowired
    private EmailTokenRepository emailTokenRepository;

    @Test
    void mustVerifyEmailBeforePosting() throws Exception {
        JsonNode user = registerUnverified("verify@cmail.carleton.ca");
        assertThat(user.get("emailVerified").asBoolean()).isFalse();
        tryToReview(user).andExpect(status().isBadRequest());

        String token = lastTokenSentTo("verify@cmail.carleton.ca");
        call("verify-email", "{\"token\":\"%s\"}".formatted(token)).andExpect(status().isNoContent());

        assertThat(send(get("/api/auth/me"), user, null).get("emailVerified").asBoolean()).isTrue();
        tryToReview(user).andExpect(status().isOk());
        call("verify-email", "{\"token\":\"%s\"}".formatted(token)).andExpect(status().isBadRequest());
    }

    @Test
    void onlyNewestVerificationLinkWorks() throws Exception {
        JsonNode user = registerUnverified("newest@cmail.carleton.ca");
        String first = lastTokenSentTo("newest@cmail.carleton.ca");
        resendVerification(user).andExpect(status().isNoContent());

        call("verify-email", "{\"token\":\"%s\"}".formatted(first)).andExpect(status().isBadRequest());
        call("verify-email", "{\"token\":\"%s\"}".formatted(lastTokenSentTo("newest@cmail.carleton.ca")))
                .andExpect(status().isNoContent());
    }

    @Test
    void resetChangesPasswordOnce() throws Exception {
        String email = "reset@cmail.carleton.ca";
        registerUnverified(email);
        forgotPassword(email);
        String token = lastTokenSentTo(email);

        reset(token, "short").andExpect(status().isBadRequest());
        reset(token, "new-password").andExpect(status().isNoContent());

        login(email, "password1").andExpect(status().isBadRequest());
        login(email, "new-password").andExpect(status().isOk());
        assertThat(userRepository.findByEmail(email).orElseThrow().getEmailVerifiedAt()).isNotNull();
        reset(token, "another-password").andExpect(status().isBadRequest());
    }

    @Test
    void resetLogsOutOlderSessions() throws Exception {
        String email = "sessions@cmail.carleton.ca";
        JsonNode session = register(email);
        me(session).andExpect(status().isOk());

        // Logins are timestamped to the second, so pretend the reset came a little later
        User user = userRepository.findByEmail(email).orElseThrow();
        user.setPasswordChangedAt(Instant.now().plusSeconds(2));
        userRepository.save(user);
        me(session).andExpect(status().isForbidden());

        // A login from just after a reset has to keep working
        forgotPassword(email);
        reset(lastTokenSentTo(email), "new-password").andExpect(status().isNoContent());
        JsonNode newSession = objectMapper.readTree(
                login(email, "new-password").andReturn().getResponse().getContentAsString());
        me(newSession).andExpect(status().isOk());
    }

    @Test
    void rejectsExpiredAndMismatchedLinks() throws Exception {
        String email = "expired@cmail.carleton.ca";
        registerUnverified(email);
        String verifyToken = lastTokenSentTo(email);
        reset(verifyToken, "new-password").andExpect(status().isBadRequest());

        for (EmailToken token : emailTokenRepository.findAll()) {
            token.setExpiresAt(Instant.now().minus(Duration.ofMinutes(1)));
            emailTokenRepository.saveAndFlush(token);
        }
        call("verify-email", "{\"token\":\"%s\"}".formatted(verifyToken)).andExpect(status().isBadRequest());
    }

    @Test
    void forgotPasswordDoesNotRevealUnknownEmails() throws Exception {
        forgotPassword("nobody@cmail.carleton.ca");
        verify(emailSender, never()).send(any(), any(), any());
    }

    @Test
    void limitsEmailsPerAddress() throws Exception {
        String email = "flood@cmail.carleton.ca";
        JsonNode user = registerUnverified(email);
        for (int i = 1; i < MAX_EMAILS; i++) {
            resendVerification(user).andExpect(status().isNoContent());
        }
        resendVerification(user).andExpect(status().isTooManyRequests());
        forgotPassword(email);
        verify(emailSender, times(MAX_EMAILS)).send(eq(email), any(), any());
    }

    @Test
    void deletingAccountDeletesItsLinks() throws Exception {
        JsonNode user = registerUnverified("leaving@cmail.carleton.ca");
        mockMvc.perform(delete("/api/auth/delete").header("Authorization", bearer(user)))
                .andExpect(status().isNoContent());
        assertThat(emailTokenRepository.count()).isZero();
    }

    @Test
    void accountDetailsNeedLogin() throws Exception {
        mockMvc.perform(get("/api/auth/me")).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/auth/resend-verification")).andExpect(status().isForbidden());
    }

    private String lastTokenSentTo(String email) {
        ArgumentCaptor<String> text = ArgumentCaptor.forClass(String.class);
        verify(emailSender, atLeastOnce()).send(eq(email), any(), text.capture());
        return text.getValue().split("#token=")[1].split("\\s")[0];
    }

    private ResultActions call(String path, String body) throws Exception {
        return mockMvc.perform(post("/api/auth/" + path).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private void forgotPassword(String email) throws Exception {
        call("forgot-password", "{\"email\":\"%s\"}".formatted(email)).andExpect(status().isNoContent());
    }

    private ResultActions reset(String token, String password) throws Exception {
        return call("reset-password", "{\"token\":\"%s\",\"password\":\"%s\"}".formatted(token, password));
    }

    private ResultActions login(String email, String password) throws Exception {
        return call("login", "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password));
    }

    private ResultActions resendVerification(JsonNode user) throws Exception {
        return mockMvc.perform(post("/api/auth/resend-verification").header("Authorization", bearer(user)));
    }

    private ResultActions me(JsonNode user) throws Exception {
        return mockMvc.perform(get("/api/auth/me").header("Authorization", bearer(user)));
    }

    private ResultActions tryToReview(JsonNode user) throws Exception {
        return mockMvc.perform(post("/api/reviews/" + courseId).header("Authorization", bearer(user))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"content\":\"Good\",\"rating\":4,\"difficulty\":2,\"workload\":3,\"anonymous\":false}"));
    }

    private static String bearer(JsonNode user) {
        return "Bearer " + user.get("token").asText();
    }
}
