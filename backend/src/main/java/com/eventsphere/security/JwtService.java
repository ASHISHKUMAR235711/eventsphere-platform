package com.eventsphere.security;

import com.eventsphere.user.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Service
public class JwtService {
    private final SecretKey secretKey;
    private final long accessExpirationMs;

    public JwtService(
            @Value("${eventsphere.security.jwt.secret}") String base64Secret,
            @Value("${eventsphere.security.jwt.access-expiration-ms}") long accessExpirationMs
    ) {
        this.secretKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(base64Secret));
        this.accessExpirationMs = accessExpirationMs;
    }

    public String generateAccessToken(User user, UUID sessionId) {
        Instant now = Instant.now();
        List<String> roles = user.getRoles().stream()
                .map(r -> r.getName().name())
                .toList();

        return Jwts.builder()
                .subject(user.getEmail())
                .claim("uid", user.getId())
                .claim("sid", sessionId.toString())
                .claim("roles", roles)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(accessExpirationMs)))
                .signWith(secretKey)
                .compact();
    }

    public Claims parseAndValidate(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public long getAccessExpirationMs() {
        return accessExpirationMs;
    }
}
