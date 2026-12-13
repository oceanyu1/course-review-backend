package com.oceancode.coursereview.services;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.*;

class EmailSenderTests {

    @Test
    void postsEmailToResend() throws Exception {
        AtomicReference<String> received = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/emails", exchange -> {
            received.set(exchange.getRequestMethod() + " " + exchange.getRequestHeaders().getFirst("Authorization")
                    + " " + exchange.getRequestHeaders().getFirst("Content-Type")
                    + " " + new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.start();
        try {
            new EmailSender(false, "Site <noreply@example.com>", "test-key",
                    "http://localhost:" + server.getAddress().getPort()).send("to@example.com", "Hi", "Body text");
        } finally {
            server.stop(0);
        }
        assertThat(received.get()).startsWith("POST Bearer test-key application/json")
                .contains("\"from\":\"Site <noreply@example.com>\"", "\"to\":[\"to@example.com\"]",
                        "\"subject\":\"Hi\"", "\"text\":\"Body text\"");
    }

    @Test
    void failedSendDoesNotThrow() {
        EmailSender sender = new EmailSender(false, "a@example.com", "test-key", "http://localhost:1");
        assertThatCode(() -> sender.send("to@example.com", "Hi", "Body")).doesNotThrowAnyException();
    }

    @Test
    void refusesToStartWithoutApiKey() {
        assertThatThrownBy(() -> new EmailSender(false, "a@example.com", "", "http://localhost:1"))
                .hasMessageContaining("RESEND_API_KEY");
    }
}
