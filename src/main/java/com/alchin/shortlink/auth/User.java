package com.alchin.shortlink.auth;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(name = "display_name", nullable = false, length = 80)
    private String name;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "session_version", nullable = false)
    private int sessionVersion;

    @Column(name = "email_verified_at")
    private Instant emailVerifiedAt;

    protected User() {}

    public User(String email, String name, String passwordHash, Instant createdAt) {
        this.email = email;
        this.name = name;
        this.passwordHash = passwordHash;
        this.createdAt = createdAt;
    }

    /** Sets a new password hash and invalidates every session issued before. */
    public void changePassword(String passwordHash) {
        this.passwordHash = passwordHash;
        this.sessionVersion++;
    }

    public void markEmailVerified(Instant now) {
        if (emailVerifiedAt == null) emailVerifiedAt = now;
    }

    public boolean isEmailVerified() { return emailVerifiedAt != null; }
    public Instant getEmailVerifiedAt() { return emailVerifiedAt; }
    public Long getId() { return id; }
    public int getSessionVersion() { return sessionVersion; }
    public String getEmail() { return email; }
    public String getName() { return name; }
    public String getPasswordHash() { return passwordHash; }
    public Instant getCreatedAt() { return createdAt; }
}
