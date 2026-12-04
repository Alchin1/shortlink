package com.alchin.shortlink.auth;

import com.alchin.shortlink.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;

/** Derives independent keys for token signing and analytics hashing from the single JWT_SECRET. */
@Component
public class SigningKeys {
    private static final Logger log = LoggerFactory.getLogger(SigningKeys.class);

    private final SecretKey jwtKey;
    private final byte[] analyticsKey;

    public SigningKeys(AppProperties properties) {
        String secret = properties.jwt().secret();
        byte[] material;
        if (secret == null || secret.isBlank()) {
            material = new byte[64];
            new SecureRandom().nextBytes(material);
            log.warn("JWT_SECRET is not set: using a random key. Sessions will not survive a restart.");
        } else {
            material = secret.getBytes(StandardCharsets.UTF_8);
            if (material.length < 32) {
                throw new IllegalStateException("JWT_SECRET must be at least 32 bytes long");
            }
        }
        this.jwtKey = new SecretKeySpec(derive(material, "shortlink-jwt"), "HmacSHA256");
        this.analyticsKey = derive(material, "shortlink-analytics");
    }

    public SecretKey jwtKey() {
        return jwtKey;
    }

    public byte[] analyticsKey() {
        return analyticsKey.clone();
    }

    static byte[] derive(byte[] material, String label) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(material, "HmacSHA256"));
            return mac.doFinal(label.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
