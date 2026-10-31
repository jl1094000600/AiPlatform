package com.aipal.service;

import com.aipal.config.WorkflowReliabilitySchemaInitializer;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** New installations must not mistake another local database's columns for their own. */
class WorkflowSchemaRepairVerificationTest {
    @Test
    void anotherSchemasLeaseColumnsCannotSuppressMigrationOfTheCurrentDatabase() throws Exception {
        DataSource source = mock(DataSource.class);
        Connection connection = mock(Connection.class);
        Statement statement = mock(Statement.class);
        DatabaseMetaData metadata = mock(DatabaseMetaData.class);
        when(source.getConnection()).thenReturn(connection);
        when(connection.createStatement()).thenReturn(statement);
        when(connection.getCatalog()).thenReturn("isolated_uat");
        when(connection.getMetaData()).thenReturn(metadata);
        when(metadata.getColumns(any(), any(), any(), any())).thenAnswer(invocation -> {
            ResultSet columns = mock(ResultSet.class);
            // The current schema is empty, while another schema already has each lease column.
            when(columns.next()).thenReturn(!"isolated_uat".equals(invocation.getArgument(0)), false);
            return columns;
        });

        new WorkflowReliabilitySchemaInitializer(source).run(null);

        verify(statement).executeUpdate("ALTER TABLE ai_workflow_execution ADD COLUMN owner VARCHAR(128) DEFAULT NULL");
        verify(statement).executeUpdate("ALTER TABLE ai_workflow_execution ADD COLUMN lease_until DATETIME DEFAULT NULL");
        verify(statement).executeUpdate("ALTER TABLE ai_workflow_execution ADD COLUMN cancel_requested INT DEFAULT 0");
        verify(statement).executeUpdate("ALTER TABLE ai_workflow_execution ADD COLUMN recover_count INT DEFAULT 0");
    }
}
