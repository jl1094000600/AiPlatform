package com.aipal.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.Statement;

/**
 * W4 reliability columns and append-only execution event table.
 */
@Component
@Slf4j
public class WorkflowReliabilitySchemaInitializer implements ApplicationRunner {

    private final DataSource dataSource;

    public WorkflowReliabilitySchemaInitializer(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        try (Connection connection = dataSource.getConnection()) {
            try (Statement statement = connection.createStatement()) {
            addColumnIfMissing(connection, statement, "ai_workflow_execution", "owner",
                    "ALTER TABLE ai_workflow_execution ADD COLUMN owner VARCHAR(128) DEFAULT NULL");
            addColumnIfMissing(connection, statement, "ai_workflow_execution", "lease_until",
                    "ALTER TABLE ai_workflow_execution ADD COLUMN lease_until DATETIME DEFAULT NULL");
            addColumnIfMissing(connection, statement, "ai_workflow_execution", "cancel_requested",
                    "ALTER TABLE ai_workflow_execution ADD COLUMN cancel_requested INT DEFAULT 0");
            addColumnIfMissing(connection, statement, "ai_workflow_execution", "recover_count",
                    "ALTER TABLE ai_workflow_execution ADD COLUMN recover_count INT DEFAULT 0");
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS ai_workflow_execution_event (
                        id BIGINT AUTO_INCREMENT PRIMARY KEY,
                        tenant_id BIGINT DEFAULT NULL,
                        execution_id VARCHAR(64) NOT NULL,
                        event_type VARCHAR(32) NOT NULL,
                        node_id VARCHAR(64) DEFAULT NULL,
                        message VARCHAR(1024) DEFAULT NULL,
                        is_deleted INT DEFAULT 0,
                        create_time DATETIME DEFAULT CURRENT_TIMESTAMP
                    )
                    """);
            addIndexIfMissing(connection, statement, "ai_workflow_execution_event", "idx_wf_exec_event",
                    "CREATE INDEX idx_wf_exec_event ON ai_workflow_execution_event (execution_id, id)");
            }
        } catch (Exception e) {
            // RV-005: a failed lease-column migration must stay visible; silent skips
            // left fresh databases unable to trigger workflows at all. However, a
            // schema without the execution table at all is not this migration's job.
            if (!tableExistsQuietly()) {
                log.warn("Workflow reliability schema init skipped (table absent): {}", e.getMessage());
                return;
            }
            throw new IllegalStateException("Workflow reliability schema init failed: " + e.getMessage(), e);
        }
    }

    private boolean tableExistsQuietly() {
        try (Connection connection = dataSource.getConnection()) {
            return tableExists(connection, "ai_workflow_execution");
        } catch (Exception e) {
            return false;
        }
    }

    private boolean tableExists(Connection connection, String table) {
        try (ResultSet rs = connection.getMetaData().getTables(connection.getCatalog(), null, table, null)) {
            return rs != null && rs.next();
        } catch (Exception e) {
            return false;
        }
    }

    private void addColumnIfMissing(Connection connection, Statement statement,
                                    String table, String column, String ddl) throws Exception {
        DatabaseMetaData meta = connection.getMetaData();
        // RV-005: scope the metadata lookup to the current catalog; an unscoped query
        // can see same-named columns in other schemas and wrongly skip this database.
        String catalog = connection.getCatalog();
        try (ResultSet rs = meta.getColumns(catalog, null, table, column)) {
            if (rs != null && rs.next()) {
                return;
            }
        }
        try {
            statement.executeUpdate(ddl);
        } catch (Exception e) {
            // Concurrent init may have added the column between check and DDL.
            try (ResultSet rs = meta.getColumns(catalog, null, table, column)) {
                if (rs == null || !rs.next()) {
                    throw e;
                }
            }
        }
    }

    /** MySQL has no CREATE INDEX IF NOT EXISTS; probe metadata then create. */
    private void addIndexIfMissing(Connection connection, Statement statement,
                                   String table, String index, String ddl) throws Exception {
        DatabaseMetaData meta = connection.getMetaData();
        String catalog = connection.getCatalog();
        if (hasIndex(meta, catalog, table, index)) {
            return;
        }
        try {
            statement.executeUpdate(ddl);
        } catch (Exception e) {
            if (!hasIndex(meta, catalog, table, index)) {
                throw e;
            }
        }
    }

    private boolean hasIndex(DatabaseMetaData meta, String catalog, String table, String index) {
        try (ResultSet rs = meta.getIndexInfo(catalog, null, table, false, false)) {
            if (rs == null) return false;
            while (rs.next()) {
                if (index.equalsIgnoreCase(rs.getString("INDEX_NAME"))) return true;
            }
        } catch (Exception e) {
            return false;
        }
        return false;
    }
}
