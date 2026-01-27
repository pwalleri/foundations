package com.maildock.tenant;

import java.util.UUID;

public final class TenantSchema {
    private TenantSchema() {}
    public static String schemaFor(UUID tenantId) {
        return "t_" + tenantId.toString().replace("-", "");
    }
}
