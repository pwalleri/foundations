package com.maildock.auth;

import com.maildock.tenant.TenantContext;
import com.maildock.tenant.TenantMigrator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

public class UserRepositoryTest {

    private static final UUID DEMO_TENANT = UUID.fromString("00000000-0000-0000-0000-000000000001");

    private DataSource ds;
    private TenantMigrator migrator;
    private UserRepository repo;

    @BeforeEach
    void setup() {
        TenantContext.set(DEMO_TENANT);

        ds = mock(DataSource.class);
        migrator = mock(TenantMigrator.class);
        when(migrator.autoMigrateEnabled()).thenReturn(true);

        repo = new UserRepository();
        repo.ds = ds;
        repo.migrator = migrator;
    }

    @AfterEach
    void cleanup() {
        TenantContext.clear();
    }

    @Test
    void findByEmail_autoMigratesAndRetriesOnMissingRelation() throws Exception {
        Connection c1 = mock(Connection.class);
        Connection c2 = mock(Connection.class);
        when(ds.getConnection()).thenReturn(c1, c2);

        PreparedStatement psSearch1 = mock(PreparedStatement.class);
        PreparedStatement psQuery1 = mock(PreparedStatement.class);
        when(c1.prepareStatement(anyString())).thenAnswer(inv -> {
            String sql = inv.getArgument(0, String.class);
            return sql.startsWith("SET search_path") ? psSearch1 : psQuery1;
        });
        when(psQuery1.executeQuery()).thenThrow(new SQLException("relation \"users\" does not exist", "42P01"));

        PreparedStatement psSearch2 = mock(PreparedStatement.class);
        PreparedStatement psQuery2 = mock(PreparedStatement.class);
        ResultSet rs = mock(ResultSet.class);
        when(c2.prepareStatement(anyString())).thenAnswer(inv -> {
            String sql = inv.getArgument(0, String.class);
            return sql.startsWith("SET search_path") ? psSearch2 : psQuery2;
        });
        when(psQuery2.executeQuery()).thenReturn(rs);
        when(rs.next()).thenReturn(true);
        when(rs.getObject("id")).thenReturn(UUID.fromString("11111111-1111-1111-1111-111111111111"));
        when(rs.getString("email")).thenReturn("admin@demo.com");
        when(rs.getString("password_hash")).thenReturn("hash");
        when(rs.getBoolean("is_active")).thenReturn(true);

        UserRepository.UserRecord u = repo.findByEmail("admin@demo.com");
        assertNotNull(u);
        assertEquals("admin@demo.com", u.email());

        verify(migrator).migrate(DEMO_TENANT);
        verify(ds, times(2)).getConnection();
    }

    @Test
    void findByEmail_throwsOnNonMissingRelationSqlError() throws Exception {
        Connection c = mock(Connection.class);
        when(ds.getConnection()).thenReturn(c);

        PreparedStatement psSearch = mock(PreparedStatement.class);
        PreparedStatement psQuery = mock(PreparedStatement.class);
        when(c.prepareStatement(anyString())).thenAnswer(inv -> {
            String sql = inv.getArgument(0, String.class);
            return sql.startsWith("SET search_path") ? psSearch : psQuery;
        });
        when(psQuery.executeQuery()).thenThrow(new SQLException("permission denied", "42501"));

        RuntimeException ex = assertThrows(RuntimeException.class, () -> repo.findByEmail("admin@demo.com"));
        assertTrue(ex.getMessage().contains("DB query failed"));

        verify(migrator, never()).migrate(any());
    }
}
