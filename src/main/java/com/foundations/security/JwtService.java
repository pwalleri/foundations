package com.foundations.security;

import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import jakarta.enterprise.context.ApplicationScoped;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;

@ApplicationScoped
public class JwtService {

    private static final String ISSUER = "foundations";
    private static final long ACCESS_TOKEN_SECONDS = 15 * 60;

    private byte[] secret() {
        String s = System.getenv("FOUNDATIONS_JWT_SECRET");
        if (s == null || s.isBlank()) {
            s = System.getProperty("foundations.jwt.secret");
        }
        if (s == null || s.isBlank()) {
            throw new IllegalStateException("Missing FOUNDATIONS_JWT_SECRET env var (or -Dfoundations.jwt.secret)");
        }
        byte[] bytes = s.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("FOUNDATIONS_JWT_SECRET must be at least 32 bytes");
        }
        return bytes;
    }

    public String issueToken(String subjectEmail, Map<String, Object> claims) {
        try {
            Instant now = Instant.now();
            JWTClaimsSet.Builder b = new JWTClaimsSet.Builder()
                    .issuer(ISSUER)
                    .subject(subjectEmail)
                    .issueTime(Date.from(now))
                    .expirationTime(Date.from(now.plusSeconds(ACCESS_TOKEN_SECONDS)));

            if (claims != null) {
                claims.forEach(b::claim);
            }

            SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), b.build());
            jwt.sign(new MACSigner(secret()));
            return jwt.serialize();
        } catch (Exception e) {
            throw new RuntimeException("Failed to issue token", e);
        }
    }

    public JWTClaimsSet parseAndVerify(String token) {
        try {
            SignedJWT jwt = SignedJWT.parse(token);
            if (!jwt.verify(new MACVerifier(secret()))) {
                throw new SecurityException("Invalid signature");
            }
            JWTClaimsSet claims = jwt.getJWTClaimsSet();
            // basic checks
            if (!ISSUER.equals(claims.getIssuer())) {
                throw new SecurityException("Invalid issuer");
            }
            Date exp = claims.getExpirationTime();
            if (exp == null || exp.before(new Date())) {
                throw new SecurityException("Token expired");
            }
            return claims;
        } catch (SecurityException se) {
            throw se;
        } catch (Exception e) {
            throw new SecurityException("Invalid token", e);
        }
    }
}
