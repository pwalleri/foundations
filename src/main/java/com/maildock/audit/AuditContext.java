package com.maildock.audit;

import jakarta.enterprise.context.RequestScoped;
import java.util.List;
import java.util.UUID;

@RequestScoped
public class AuditContext {
    private UUID tenantId;
    private String correlationId;
    private String actorEmail;
    private List<String> actorRoles;

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public String getCorrelationId() { return correlationId; }
    public void setCorrelationId(String correlationId) { this.correlationId = correlationId; }

    public String getActorEmail() { return actorEmail; }
    public void setActorEmail(String actorEmail) { this.actorEmail = actorEmail; }

    public List<String> getActorRoles() { return actorRoles; }
    public void setActorRoles(List<String> actorRoles) { this.actorRoles = actorRoles; }
}
