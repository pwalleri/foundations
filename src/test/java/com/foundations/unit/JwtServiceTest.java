package com.foundations.unit;

import com.foundations.security.JwtService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class JwtServiceTest {

    @Test
    void token_round_trip() {
        System.setProperty("foundations.jwt.secret", "0123456789abcdef0123456789abcdef");
        JwtService jwt = new JwtService();

        String token = jwt.issueToken("admin@foundations.dev", Map.of(
                "user_id", "00000000-0000-0000-0000-000000000010",
                "org_id", "00000000-0000-0000-0000-000000000001",
                "roles", List.of("PLATFORM_ADMIN", "ORG_ADMIN")
        ));
        assertNotNull(token);

        var claims = jwt.parseAndVerify(token);
        assertEquals("foundations", claims.getIssuer());
        assertEquals("admin@foundations.dev", claims.getSubject());
    }
}
