package com.maildock.tenant;

import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

public class TenantSchemaTest {
    @Test
    void schemaNameIsStable() {
        UUID id = UUID.fromString("00000000-0000-0000-0000-000000000001");
        assertEquals("t_00000000000000000000000000000001", TenantSchema.schemaFor(id));
    }
}
