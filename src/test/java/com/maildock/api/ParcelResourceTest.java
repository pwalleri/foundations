package com.maildock.api;

import com.maildock.auth.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ParcelResourceTest {

    private String token;

    @BeforeEach
    void setup() {
        JwtService jwt = new JwtService();
        token = jwt.issueToken("admin@demo.com",
                java.util.List.of("ORG_ADMIN", "MAIL_CLERK"));
    }

    @Test
    void jwtIsIssued() {
        assertNotNull(token);
        assertTrue(token.length() > 20);
    }

    // NOTE:
    // Full HTTP tests come after UI or client module.
    // These unit tests lock behavior, not transport.
}
