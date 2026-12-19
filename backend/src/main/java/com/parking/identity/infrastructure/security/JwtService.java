package com.parking.identity.infrastructure.security;

import com.parking.identity.application.port.IssuedToken;
import com.parking.identity.application.port.TokenIssuer;
import com.parking.identity.domain.model.AdminUser;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class JwtService implements TokenIssuer {

    public record Claims(UUID userId, int tokenVersion) {}

    private static final String VERSION_CLAIM = "tv";

    private final SecretKey key;
    private final Duration ttl;
    private final Clock clock;

    public JwtService(@Value("${app.security.jwt.secret}") String secretBase64,
                      @Value("${app.security.jwt.expiration-minutes:480}") long expirationMinutes,
                      Clock clock) {
        byte[] bytes;
        try {
            bytes = Decoders.BASE64.decode(secretBase64.trim());
        } catch (RuntimeException e) {
            throw new IllegalStateException("JWT_SECRET debe estar en Base64 (generalo con: openssl rand -base64 48)");
        }
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET debe tener al menos 32 bytes (openssl rand -base64 48)");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
        this.ttl = Duration.ofMinutes(expirationMinutes);
        this.clock = clock;
    }

    @Override
    public IssuedToken issue(AdminUser user) {
        Instant now = clock.instant();
        Instant expiresAt = now.plus(ttl);
        String token = Jwts.builder()
            .subject(user.id().value().toString())
            .claim(VERSION_CLAIM, user.tokenVersion())
            .issuedAt(Date.from(now))
            .expiration(Date.from(expiresAt))
            .signWith(key)
            .compact();
        return new IssuedToken(token, expiresAt);
    }

    public Optional<Claims> parse(String token) {
        try {
            var payload = Jwts.parser()
                .verifyWith(key)
                .clock(() -> Date.from(clock.instant()))
                .build()
                .parseSignedClaims(token)
                .getPayload();
            Integer version = payload.get(VERSION_CLAIM, Integer.class);
            if (version == null) {
                return Optional.empty();
            }
            return Optional.of(new Claims(UUID.fromString(payload.getSubject()), version));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
