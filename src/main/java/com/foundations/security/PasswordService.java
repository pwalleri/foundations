package com.foundations.security;

import de.mkammerer.argon2.Argon2;
import de.mkammerer.argon2.Argon2Factory;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class PasswordService {

    // Tuned for server-side dev baseline; can be raised in production profile.
    private static final int ITERATIONS = 3;
    private static final int MEMORY_KIB = 65536;
    private static final int PARALLELISM = 1;

    private final Argon2 argon2 = Argon2Factory.create(Argon2Factory.Argon2Types.ARGON2id);

    public String hash(char[] password) {
        return argon2.hash(ITERATIONS, MEMORY_KIB, PARALLELISM, password);
    }

    public boolean verify(String hash, char[] password) {
        if (hash == null || password == null) return false;
        return argon2.verify(hash, password);
    }
}
