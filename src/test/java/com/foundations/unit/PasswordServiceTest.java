package com.foundations.unit;

import com.foundations.security.PasswordService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class PasswordServiceTest {

    @Test
    void hash_and_verify() {
        PasswordService ps = new PasswordService();
        String hash = ps.hash("admin123".toCharArray());
        assertNotNull(hash);
        assertTrue(ps.verify(hash, "admin123".toCharArray()));
        assertFalse(ps.verify(hash, "wrong".toCharArray()));
    }
}
