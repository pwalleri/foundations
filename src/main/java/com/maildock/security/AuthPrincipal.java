package com.maildock.security;

import jakarta.enterprise.context.RequestScoped;
import java.security.Principal;
import java.util.Collections;
import java.util.List;

@RequestScoped
public class AuthPrincipal implements Principal {
    private String email;
    private List<String> roles = Collections.emptyList();

    public String getEmail() { return email; }

    @Override
    public String getName() { return email; }
    public void setEmail(String email) { this.email = email; }

    public List<String> getRoles() { return roles; }
    public void setRoles(List<String> roles) {
        this.roles = (roles == null) ? Collections.emptyList() : List.copyOf(roles);
    }
}
