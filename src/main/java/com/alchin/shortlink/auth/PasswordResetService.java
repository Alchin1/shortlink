package com.alchin.shortlink.auth;

import com.alchin.shortlink.common.ApiException;
import com.alchin.shortlink.mail.Mailer;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

@Service
public class PasswordResetService {
    static final Duration TOKEN_TTL = Duration.ofHours(1);
    /** At most one reset email per account in this period, to prevent inbox flooding. */
    static final Duration RESEND_INTERVAL = Duration.ofMinutes(1);

    private final UserRepository users;
    private final AuthTokens tokens;
    private final AuthService auth;
    private final Mailer mailer;
    private final java.time.Clock clock;

    public PasswordResetService(UserRepository users, AuthTokens tokens, AuthService auth, Mailer mailer, java.time.Clock clock) {
        this.clock = clock;
        this.users = users;
        this.tokens = tokens;
        this.auth = auth;
        this.mailer = mailer;
    }

    /**
     * Emails a reset link if the account exists. The response is the same either way, so the
     * endpoint cannot be used to find out which emails have accounts.
     */
    @Transactional
    public void requestReset(String email, String baseUrl) {
        requireEmail();
        users.findByEmail(AuthService.normalizeEmail(email)).ifPresent(user -> {
            if (tokens.issuedWithin(user.getId(), AuthTokens.Purpose.RESET_PASSWORD, RESEND_INTERVAL)) return;
            String token = tokens.issue(user.getId(), AuthTokens.Purpose.RESET_PASSWORD, TOKEN_TTL);
            String link = baseUrl + "/reset-password?token=" + URLEncoder.encode(token, StandardCharsets.UTF_8);
            mailer.send(AccountEmails.passwordReset(user, link));
        });
    }

    /** Sets a new password with a token from the email; all existing sessions are signed out. */
    @Transactional
    public void reset(String token, String newPassword) {
        AuthService.validatePassword(newPassword);
        long userId = tokens.consume(token, AuthTokens.Purpose.RESET_PASSWORD)
                .orElseThrow(() -> ApiException.badRequest("This reset link is invalid or has expired. Please request a new one."));
        User user = users.findById(userId)
                .orElseThrow(() -> ApiException.badRequest("This reset link is invalid or has expired. Please request a new one."));
        user.markEmailVerified(clock.instant()); // the link proves the user controls the inbox
        auth.setPassword(user, newPassword);
    }

    private void requireEmail() {
        if (!mailer.isEnabled()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Password reset by email is not available on this server.");
        }
    }
}
