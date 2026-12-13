package com.oceancode.coursereview.services;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/** Sends email through Resend (https://resend.com), or just logs it when email.log-only is set. */
@Slf4j
@Component
public class EmailSender {

    private final boolean logOnly;
    private final String from;
    private final RestClient restClient;

    public EmailSender(@Value("${email.log-only}") boolean logOnly,
                       @Value("${email.from}") String from,
                       @Value("${resend.api-key}") String apiKey,
                       @Value("${resend.url}") String url) {
        if (!logOnly && apiKey.isBlank()) {
            throw new IllegalStateException("Set RESEND_API_KEY, or set EMAIL_LOG_ONLY=true for local development");
        }
        this.logOnly = logOnly;
        this.from = from;

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(10));
        this.restClient = RestClient.builder()
                .requestFactory(requestFactory)
                .baseUrl(url)
                .defaultHeaders(headers -> headers.setBearerAuth(apiKey.trim()))
                .build();
    }

    // Async so a slow email service doesn't hold up the request
    @Async
    public void send(String to, String subject, String text) {
        if (logOnly) {
            log.info("Email not sent (log-only mode)\nTo: {}\nSubject: {}\n\n{}", to, subject, text);
            return;
        }
        try {
            restClient.post()
                    .uri("/emails")
                    .body(Map.of("from", from, "to", List.of(to), "subject", subject, "text", text))
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception e) {
            // The user can request another email, so there is nothing more to do here
            log.error("Failed to send \"{}\" email: {}", subject, e.getMessage());
        }
    }
}
