package com.foundations.guard;

import com.foundations.JakartaRestConfiguration;
import jakarta.ws.rs.ApplicationPath;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Guardrail: keep the public URL stable across every product that builds on Foundations.
 */
public class ApiLockedPathsTest {

    @Test
    void applicationPath_isLockedToApi() {
        ApplicationPath ap = JakartaRestConfiguration.class.getAnnotation(ApplicationPath.class);
        assertNotNull(ap, "JakartaRestConfiguration must have @ApplicationPath");
        assertEquals("/api", ap.value(), "Do NOT change the public base path");
    }
}
