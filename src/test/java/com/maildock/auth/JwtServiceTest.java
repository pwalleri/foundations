package com.maildock.auth;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class JwtServiceTest {

    @Test
    void tokenRoundTrip() {
        System.setProperty("MAILDOCK_JWT_SECRET", "0123456789abcdef0123456789abcdef");
        JwtService jwt = new JwtService();

        String t = jwt.issueToken("admin@demo.com", java.util.List.of("ORG_ADMIN"));
        assertNotNull(t);

        var claims = jwt.parse(t);
        assertEquals("admin@demo.com", claims.getSubject());
        assertEquals("maildock", claims.getIssuer());
    }
}
