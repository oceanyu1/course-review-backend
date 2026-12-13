package com.oceancode.coursereview.services;

import com.oceancode.coursereview.domain.entities.EmailToken;

import java.time.Duration;
import java.util.UUID;

public interface EmailTokenService {
    /** Creates a token, replacing any earlier one of the same type, and returns the value to send. */
    String issue(UUID userId, EmailToken.Type type, Duration validFor);

    /** Uses up a token and returns the id of the user it was sent to. */
    UUID consume(String token, EmailToken.Type type);

    void deleteAllForUser(UUID userId);
}
