package com.maildock.auth;

import com.maildock.config.Env;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.enterprise.context.ApplicationScoped;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;

@ApplicationScoped
public class JwtService {

    private static final String ENV_SECRET = "MAILDOCK_JWT_SECRET";
    private static final String ISSUER = "maildock";
    private static final String ROLES_CLAIM = "roles";

    private volatile SecretKey key;

    private SecretKey key() {
        if (key != null) return key;
        String secret = Env.get(ENV_SECRET, null);
        if (secret == null || secret.length() < 32) {
            throw new IllegalStateException("Missing/weak " + ENV_SECRET + " (min 32 chars).");
        }
        key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        return key;
    }

    public String issueToken(String email, List<String> roles) {
        Instant now = Instant.now();
        Instant exp = now.plusSeconds(3600);

        return Jwts.builder()
                .issuer(ISSUER)
                .subject(email)
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .claim(ROLES_CLAIM, roles)
                .signWith(key())
                .compact();
    }

    public Claims parse(String jwt) {
        return Jwts.parser()
                .verifyWith(key())
                .requireIssuer(ISSUER)
                .build()
                .parseSignedClaims(jwt)
                .getPayload();
    }
}
