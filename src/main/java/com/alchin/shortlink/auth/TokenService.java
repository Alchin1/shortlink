package com.alchin.shortlink.auth;

import com.alchin.shortlink.config.AppProperties;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/** Issues and verifies HS256-signed JWTs. */
@Service
public class TokenService {
    static final String ISSUER = "shortlink";
    static final String VERSION_CLAIM = "ver";

    /** A valid token's user and the session version it was issued with. */
    public record Verified(AuthUser user, int sessionVersion) {}

    private final JwtEncoder encoder;
    private final JwtDecoder decoder;
    private final Duration ttl;
    private final Clock clock;

    public TokenService(SigningKeys keys, AppProperties properties, Clock clock) {
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(keys.jwtKey()));
        NimbusJwtDecoder nimbus = NimbusJwtDecoder.withSecretKey(keys.jwtKey()).macAlgorithm(MacAlgorithm.HS256).build();
        nimbus.setJwtValidator(JwtValidators.createDefaultWithIssuer(ISSUER));
        this.decoder = nimbus;
        this.ttl = properties.jwt().ttl();
        this.clock = clock;
    }

    public String issue(User user) {
        Instant now = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiresAt(now.plus(ttl))
                .claim("email", user.getEmail())
                .claim(VERSION_CLAIM, user.getSessionVersion())
                .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    public Optional<AuthUser> verify(String token) {
        try {
            Jwt jwt = decoder.decode(token);
            return Optional.of(new AuthUser(Long.valueOf(jwt.getSubject()), jwt.getClaimAsString("email")));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public Optional<Verified> verifyWithVersion(String token) {
        try {
            Jwt jwt = decoder.decode(token);
            Object version = jwt.getClaim(VERSION_CLAIM);
            int v = version instanceof Number n ? n.intValue() : 0; // tokens from before versioning count as 0
            return Optional.of(new Verified(new AuthUser(Long.valueOf(jwt.getSubject()), jwt.getClaimAsString("email")), v));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public Duration ttl() {
        return ttl;
    }
}
