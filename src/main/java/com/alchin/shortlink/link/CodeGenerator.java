package com.alchin.shortlink.link;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/** Random base62 codes: 62^7 ≈ 3.5 trillion combinations for the default length. */
@Component
public class CodeGenerator {
    private static final String ALPHABET = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private final SecureRandom random = new SecureRandom();

    public String next(int length) {
        StringBuilder builder = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            builder.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return builder.toString();
    }
}
