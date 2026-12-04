package com.alchin.shortlink.auth;

import com.alchin.shortlink.auth.AuthDtos.RegisterRequest;
import com.alchin.shortlink.common.ApiException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Locale;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final SessionVersions sessionVersions;
    private final LoginThrottle throttle;
    /** Compared against when the email is unknown so both failure paths take similar time. */
    private final String dummyHash;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, Clock clock, SessionVersions sessionVersions,
                       LoginThrottle throttle) {
        this.throttle = throttle;
        this.sessionVersions = sessionVersions;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.dummyHash = passwordEncoder.encode("shortlink-timing-equalizer");
    }

    @Transactional
    public User register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        validatePassword(request.password());
        if (users.existsByEmail(email)) {
            throw ApiException.conflict("An account with this email already exists.");
        }
        try {
            return users.saveAndFlush(new User(email, request.name().trim(), passwordEncoder.encode(request.password()), clock.instant()));
        } catch (DataIntegrityViolationException e) {
            throw ApiException.conflict("An account with this email already exists.");
        }
    }

    @Transactional(readOnly = true)
    public User authenticate(String email, String password) {
        String normalized = normalizeEmail(email);
        throttle.checkAllowed(normalized);
        User user = users.findByEmail(normalized).orElse(null);
        if (user == null) {
            passwordEncoder.matches(password, dummyHash);
            throttle.recordFailure(normalized); // unknown emails are throttled too, so the lock reveals nothing
            throw ApiException.unauthorized("Invalid email or password.");
        }
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throttle.recordFailure(normalized);
            throw ApiException.unauthorized("Invalid email or password.");
        }
        throttle.recordSuccess(normalized);
        return user;
    }

    @Transactional(readOnly = true)
    public User currentUser(AuthUser principal) {
        if (principal == null) throw ApiException.unauthorized("Please sign in to continue.");
        return users.findById(principal.id())
                .orElseThrow(() -> ApiException.unauthorized("Your account no longer exists."));
    }

    /** Changes the password and signs out every other session; returns the updated user. */
    @Transactional
    public User changePassword(AuthUser principal, String currentPassword, String newPassword) {
        User user = currentUser(principal);
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw ApiException.badRequest("The current password is incorrect.");
        }
        validatePassword(newPassword);
        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            throw ApiException.badRequest("Choose a password different from the current one.");
        }
        setPassword(user, newPassword);
        return user;
    }

    /** Stores a new password hash and invalidates all existing sessions of the user. */
    void setPassword(User user, String newPassword) {
        throttle.recordSuccess(user.getEmail());
        user.changePassword(passwordEncoder.encode(newPassword));
        users.saveAndFlush(user);
        sessionVersions.invalidate(user.getId());
    }

    @Transactional
    public void deleteAccount(AuthUser principal, String password) {
        User user = currentUser(principal);
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw ApiException.badRequest("The password is incorrect.");
        }
        users.delete(user);
        sessionVersions.invalidate(user.getId());
    }

    static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    static void validatePassword(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw ApiException.badRequest("Password must be at most 72 bytes.");
        }
        boolean letter = password.chars().anyMatch(Character::isLetter);
        boolean digit = password.chars().anyMatch(Character::isDigit);
        if (!letter || !digit) {
            throw ApiException.badRequest("Password must contain at least one letter and one number.");
        }
    }
}
