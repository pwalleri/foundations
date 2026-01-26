package com.foundations;

import jakarta.ws.rs.ApplicationPath;
import jakarta.ws.rs.core.Application;

/**
 * Global JAX-RS application.
 *
 * IMPORTANT: We lock this to /api so every product built on Foundations has
 * consistent URLs.
 */
@ApplicationPath("/api")
public class JakartaRestConfiguration extends Application {
}
