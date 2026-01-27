package com.foundations.unit;

import com.foundations.audit.AuditContext;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class AuditContextTest {

    @Test
    void correlationIdIsStablePerThread() {
        UUID a = AuditContext.correlationId();
        UUID b = AuditContext.correlationId();
        assertNotNull(a);
        assertEquals(a, b);
        AuditContext.clear();
        UUID c = AuditContext.correlationId();
        assertNotNull(c);
        assertNotEquals(a, c);
        AuditContext.clear();
    }
}
