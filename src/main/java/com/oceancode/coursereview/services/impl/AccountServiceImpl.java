package com.oceancode.coursereview.services.impl;

import com.oceancode.coursereview.domain.entities.EmailToken;
import com.oceancode.coursereview.domain.entities.User;
import com.oceancode.coursereview.exceptions.InvalidEmailTokenException;
import com.oceancode.coursereview.repositories.UserRepository;
import com.oceancode.coursereview.security.EmailSendLimiter;
import com.oceancode.coursereview.security.LoginAttemptLimiter;
import com.oceancode.coursereview.services.AccountService;
import com.oceancode.coursereview.services.EmailSender;
import com.oceancode.coursereview.services.EmailTokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {

    private static final Duration VERIFY_LINK_DURATION = Duration.ofHours(24);
    private static final Duration RESET_LINK_DURATION = Duration.ofHours(1);

    private final UserRepository userRepository;
    private final EmailTokenService emailTokenService;
    private final EmailSender emailSender;
    private final EmailSendLimiter emailSendLimiter;
    private final LoginAttemptLimiter loginAttemptLimiter;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    // The emails leave out the user's name on purpose. Anyone can sign up with someone else's
    // address, so including it would let them put their own text in an email we send.

    @Override
    public boolean sendVerificationEmail(User user) {
        if (!emailSendLimiter.tryAttempt(user.getEmail())) {
            return false;
        }
        String token = emailTokenService.issue(user.getId(), EmailToken.Type.VERIFY_EMAIL, VERIFY_LINK_DURATION);
        emailSender.send(user.getEmail(), "Verify your RavensRate email", """
                Open this link to verify your email and start posting reviews on RavensRate:

                %s

                The link expires in 24 hours. If you didn't create a RavensRate account, you can ignore this email.
                """.formatted(link("/verify-email", token)));
        return true;
    }

    @Override
    @Transactional
    public void verifyEmail(String token) {
        User user = consumeToken(token, EmailToken.Type.VERIFY_EMAIL);
        markEmailVerified(user);
        userRepository.save(user);
    }

    @Override
    public void requestPasswordReset(String email) {
        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null || !emailSendLimiter.tryAttempt(email)) {
            return; // The caller gives the same answer either way
        }
        String token = emailTokenService.issue(user.getId(), EmailToken.Type.RESET_PASSWORD, RESET_LINK_DURATION);
        emailSender.send(user.getEmail(), "Reset your RavensRate password", """
                Open this link to choose a new RavensRate password:

                %s

                The link expires in 1 hour. If you didn't ask for this, you can ignore this email and your password will stay the same.
                """.formatted(link("/reset-password", token)));
    }

    @Override
    @Transactional
    public void resetPassword(String token, String newPassword) {
        User user = consumeToken(token, EmailToken.Type.RESET_PASSWORD);
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setPasswordChangedAt(Instant.now());
        markEmailVerified(user); // They opened a link sent to this address
        userRepository.save(user);
        emailTokenService.deleteAllForUser(user.getId());
        loginAttemptLimiter.reset(user.getEmail());
    }

    private User consumeToken(String token, EmailToken.Type type) {
        return userRepository.findById(emailTokenService.consume(token, type))
                .orElseThrow(InvalidEmailTokenException::new);
    }

    private static void markEmailVerified(User user) {
        if (user.getEmailVerifiedAt() == null) {
            user.setEmailVerifiedAt(Instant.now());
        }
    }

    // The token goes after a # so browsers never send it to a server or in a Referer header
    private String link(String path, String token) {
        return frontendUrl + path + "#token=" + token;
    }
}
