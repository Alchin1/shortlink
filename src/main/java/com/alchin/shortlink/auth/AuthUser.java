package com.alchin.shortlink.auth;

/** The authenticated principal, reconstructed from a verified token. */
public record AuthUser(Long id, String email) {}
