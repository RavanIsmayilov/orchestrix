package com.ravan.orchestrix.auth.service;

import com.ravan.orchestrix.common.config.OrchestrixProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private final OrchestrixProperties properties;
    private final SecretKey key;

    public JwtService(OrchestrixProperties properties) {
        this.properties = properties;
        String secret = properties.getJwt().getSecret();
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            byte[] padded = new byte[32];
            System.arraycopy(bytes, 0, padded, 0, Math.min(bytes.length, 32));
            bytes = padded;
        }
        this.key = Keys.hmacShaKeyFor(bytes);
    }

    public String generateAccessToken(UUID userId, UUID tenantId, String email, String role) {
        Instant now = Instant.now();
        var builder = Jwts.builder()
                .subject(userId.toString())
                .issuer(properties.getJwt().getIssuer())
                .claim("email", email)
                .claim("type", "access")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(properties.getJwt().getAccessTokenTtlSeconds())));
        if (tenantId != null) {
            builder.claim("tenantId", tenantId.toString());
        }
        if (role != null) {
            builder.claim("role", role);
        }
        return builder.signWith(key).compact();
    }

    public Claims parseAndValidate(String token) {
        try {
            return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
        } catch (JwtException | IllegalArgumentException e) {
            throw new JwtException("Invalid or expired token", e);
        }
    }

    public String generateOpaqueRefreshToken() {
        return UUID.randomUUID().toString() + "." + UUID.randomUUID().toString().replace("-", "");
    }

    public long accessTokenTtlSeconds() {
        return properties.getJwt().getAccessTokenTtlSeconds();
    }

    public long refreshTokenTtlSeconds() {
        return properties.getJwt().getRefreshTokenTtlSeconds();
    }

    public Key rawKey() {
        return key;
    }
}
