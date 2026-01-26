package com.foundations.security;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

public class AuthPrincipal implements Principal {

    private final UUID userId;
    private final UUID orgId;
    private final String email;
    private final List<String> roles;

    public AuthPrincipal(UUID userId, UUID orgId, String email, List<String> roles) {
        this.userId = userId;
        this.orgId = orgId;
        this.email = email;
        this.roles = roles;
    }

    @Override
    public String getName() {
        return email;
    }

    public UUID userId() { return userId; }
    public UUID orgId() { return orgId; }
    public String email() { return email; }
    public List<String> roles() { return roles; }
}
