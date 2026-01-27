package com.maildock.auth;

import jakarta.enterprise.context.ApplicationScoped;
import org.mindrot.jbcrypt.BCrypt;

@ApplicationScoped
public class PasswordService {
    public String hash(String passwordPlaintext) {
        return BCrypt.hashpw(passwordPlaintext, BCrypt.gensalt(12));
    }

    public boolean verify(String passwordPlaintext, String storedHash) {
        if (passwordPlaintext == null || storedHash == null) return false;
        String normalized = storedHash.startsWith("$2b$") ? "$2a$" + storedHash.substring(4) : storedHash;
        return BCrypt.checkpw(passwordPlaintext, normalized);
    }
}
