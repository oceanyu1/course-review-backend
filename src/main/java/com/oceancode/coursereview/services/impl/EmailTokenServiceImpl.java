package com.oceancode.coursereview.services.impl;

import com.oceancode.coursereview.domain.entities.EmailToken;
import com.oceancode.coursereview.exceptions.InvalidEmailTokenException;
import com.oceancode.coursereview.repositories.EmailTokenRepository;
import com.oceancode.coursereview.services.EmailTokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EmailTokenServiceImpl implements EmailTokenService {

    private static final int TOKEN_BYTES = 32;

    private final EmailTokenRepository emailTokenRepository;
    private final SecureRandom random = new SecureRandom();

    @Override
    @Transactional
    public String issue(UUID userId, EmailToken.Type type, Duration validFor) {
        Instant now = Instant.now();
        emailTokenRepository.deleteExpiredBefore(now);
        emailTokenRepository.deleteByUserIdAndType(userId, type);

        byte[] bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        emailTokenRepository.save(EmailToken.builder()
                .tokenHash(hash(token))
                .userId(userId)
                .type(type)
                .expiresAt(now.plus(validFor))
                .build());
        return token;
    }

    @Override
    @Transactional
    public UUID consume(String token, EmailToken.Type type) {
        EmailToken emailToken = emailTokenRepository.findByTokenHashAndType(hash(token), type)
                .filter(found -> found.getExpiresAt().isAfter(Instant.now()))
                .orElseThrow(InvalidEmailTokenException::new);
        // If two requests race, only the one that deletes the row may use it
        if (emailTokenRepository.deleteTokenById(emailToken.getId()) != 1) {
            throw new InvalidEmailTokenException();
        }
        return emailToken.getUserId();
    }

    @Override
    @Transactional
    public void deleteAllForUser(UUID userId) {
        emailTokenRepository.deleteByUserId(userId);
    }

    private static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e); // Every Java runtime includes SHA-256
        }
    }
}
