package com.alchin.shortlink.auth;

import com.alchin.shortlink.common.ApiException;
import com.alchin.shortlink.mail.Mailer;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;

@Service
public class EmailVerificationService {
    static final Duration TOKEN_TTL = Duration.ofHours(24);
    static final Duration RESEND_INTERVAL = Duration.ofMinutes(1);

    private final UserRepository users;
    private final AuthTokens tokens;
    private final Mailer mailer;
    private final Clock clock;

    public EmailVerificationService(UserRepository users, AuthTokens tokens, Mailer mailer, Clock clock) {
        this.users = users;
        this.tokens = tokens;
        this.mailer = mailer;
        this.clock = clock;
    }

    /** Sends a verification email after sign-up, when email is configured. */
    @Transactional
    public void sendAfterRegistration(User user, String baseUrl) {
        if (mailer.isEnabled()) send(user, baseUrl);
    }

    /** Re-sends the verification email (at most once a minute). */
    @Transactional
    public void resend(AuthUser principal, String baseUrl) {
        if (!mailer.isEnabled()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Email verification is not available on this server.");
        }
        User user = users.findById(principal.id()).orElseThrow(() -> ApiException.unauthorized("Your account no longer exists."));
        if (user.isEmailVerified()) throw ApiException.conflict("Your email address is already verified.");
        if (tokens.issuedWithin(user.getId(), AuthTokens.Purpose.VERIFY_EMAIL, RESEND_INTERVAL)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "We just sent you an email. Please wait a minute before requesting another.");
        }
        send(user, baseUrl);
    }

    @Transactional
    public User verify(String token) {
        long userId = tokens.consume(token, AuthTokens.Purpose.VERIFY_EMAIL)
                .orElseThrow(() -> ApiException.badRequest("This verification link is invalid or has expired."));
        User user = users.findById(userId)
                .orElseThrow(() -> ApiException.badRequest("This verification link is invalid or has expired."));
        user.markEmailVerified(clock.instant());
        return users.saveAndFlush(user);
    }

    private void send(User user, String baseUrl) {
        String token = tokens.issue(user.getId(), AuthTokens.Purpose.VERIFY_EMAIL, TOKEN_TTL);
        mailer.send(AccountEmails.verifyEmail(user, baseUrl + "/verify-email?token=" + URLEncoder.encode(token, StandardCharsets.UTF_8)));
    }
}
