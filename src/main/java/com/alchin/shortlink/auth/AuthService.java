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
    /** Compared against when the email is unknown so both failure paths take similar time. */
    private final String dummyHash;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, Clock clock) {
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
        User user = users.findByEmail(normalizeEmail(email)).orElse(null);
        if (user == null) {
            passwordEncoder.matches(password, dummyHash);
            throw ApiException.unauthorized("Invalid email or password.");
        }
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw ApiException.unauthorized("Invalid email or password.");
        }
        return user;
    }

    @Transactional(readOnly = true)
    public User currentUser(AuthUser principal) {
        if (principal == null) throw ApiException.unauthorized("Please sign in to continue.");
        return users.findById(principal.id())
                .orElseThrow(() -> ApiException.unauthorized("Your account no longer exists."));
    }

    @Transactional
    public void deleteAccount(AuthUser principal, String password) {
        User user = currentUser(principal);
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw ApiException.badRequest("The password is incorrect.");
        }
        users.delete(user);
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
