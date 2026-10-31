package com.aipal.service;

import com.aipal.entity.Workflow;
import com.aipal.entity.WorkflowExecution;
import com.aipal.entity.WorkflowExecutionEvent;
import com.aipal.entity.WorkflowVersion;
import com.aipal.mapper.WorkflowExecutionEventMapper;
import com.aipal.mapper.WorkflowExecutionMapper;
import com.aipal.mapper.WorkflowMapper;
import com.aipal.mapper.WorkflowNodeRunMapper;
import com.aipal.security.TenantContext;
import com.aipal.service.memory.MemoryOrchestrator;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.AdditionalAnswers.delegatesTo;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Stronger repair acceptance: real tenant-aware SQL, with a deterministic recovery/heartbeat interleaving. */
class WorkflowRepairVerificationTest {
    private BusinessDatabase db;
    private WorkflowExecutionMapper mapper;
    private WorkflowReliabilityService reliability;
    private WorkflowExecutionServiceImpl executor;

    @BeforeEach
    void setup() throws Exception {
        TenantContext.set(new TenantContext.Context(1L, "alice", 7L, "tenant-7", false, Set.of(), Set.of()));
        db = new BusinessDatabase(new Class<?>[]{WorkflowExecution.class, WorkflowExecutionEvent.class},
                WorkflowExecutionMapper.class, WorkflowExecutionEventMapper.class);
        mapper = db.mapper(WorkflowExecutionMapper.class);
        reliability = new WorkflowReliabilityService(mapper, db.mapper(WorkflowExecutionEventMapper.class));
    }

    @AfterEach
    void cleanup() {
        if (executor != null) executor.shutdown();
        TenantContext.clear();
    }

    private void seed(String state, LocalDateTime lease) {
        WorkflowExecution execution = new WorkflowExecution();
        execution.setExecutionId("repair-exec");
        execution.setTenantId(7L);
        execution.setWorkflowId(1L);
        execution.setVersionId(11L);
        execution.setDefinitionHash("hash-1");
        execution.setStatus(state);
        execution.setOwner("worker-a");
        execution.setLeaseUntil(lease);
        execution.setStartParams("{}");
        mapper.insert(execution);
    }

    @Test
    void aWorkerWithoutTheLeaseMustNotStartExecution() {
        seed("RUNNING", LocalDateTime.now().plusMinutes(2));
        ObjectMapper json = new ObjectMapper();
        WorkflowMapper workflows = mock(WorkflowMapper.class);
        Workflow workflow = new Workflow();
        workflow.setId(1L);
        workflow.setStatus(1);
        when(workflows.selectById(1L)).thenReturn(workflow);
        WorkflowVersion version = new WorkflowVersion();
        version.setId(11L);
        version.setWorkflowId(1L);
        version.setDefinitionHash("hash-1");
        version.setDefinitionJson("""
                {"nodes":[{"id":"start","type":"START"},{"id":"end","type":"END"}],
                 "edges":[{"source":"start","target":"end"}]}
                """);
        WorkflowVersionService versions = mock(WorkflowVersionService.class);
        when(versions.requireActiveVersion(any(), any())).thenReturn(version);
        WorkflowNodeRunMapper nodes = mock(WorkflowNodeRunMapper.class);
        executor = new WorkflowExecutionServiceImpl(mapper, workflows, json,
                mock(A2AMessageService.class), mock(AgentRegistry.class),
                new WorkflowDefinitionService(json), versions, mock(WorkflowAgentRunAdapter.class),
                mock(MemoryOrchestrator.class), nodes);
        org.springframework.test.util.ReflectionTestUtils.setField(executor, "workflowReliabilityService", reliability);

        assertFalse(reliability.acquireLease("repair-exec", "competing-worker", 30));
        assertThrows(RuntimeException.class, () -> executor.startExecution("repair-exec"),
                "A rejected database lease must prevent task submission, not just log a warning");
        verifyNoInteractions(nodes);
    }

    @Test
    @SuppressWarnings("unchecked")
    void aLeaseRenewedAfterTheRecoveryReadMustNotBeFailed() {
        seed("RUNNING", LocalDateTime.now().minusMinutes(1));
        WorkflowExecutionMapper interleaved = mock(WorkflowExecutionMapper.class, delegatesTo(mapper));
        reliability = new WorkflowReliabilityService(interleaved, db.mapper(WorkflowExecutionEventMapper.class));
        doAnswer(invocation -> {
            // The scanner sees an expired snapshot; the live worker renews before its terminal update.
            List<WorkflowExecution> expired = mapper.selectList((Wrapper<WorkflowExecution>) invocation.getArgument(0));
            assertEquals(1, expired.size());
            assertTrue(reliability.heartbeat("repair-exec", "worker-a", 60));
            return expired;
        }).when(interleaved).selectList(any(Wrapper.class));

        assertEquals(0, reliability.recoverExpiredLeases("scanner"),
                "Recovery must recheck the expired lease atomically when marking FAILED");
        assertEquals("RUNNING", db.jdbc.queryForObject("SELECT status FROM ai_workflow_execution", String.class));
        assertEquals(0, db.jdbc.queryForObject("SELECT COUNT(*) FROM ai_workflow_execution_event", Integer.class));
    }
}
