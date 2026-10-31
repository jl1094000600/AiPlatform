package com.aipal.service;

import com.aipal.entity.WorkflowExecution;
import com.aipal.entity.WorkflowExecutionEvent;
import com.aipal.mapper.WorkflowExecutionMapper;
import com.aipal.mapper.WorkflowExecutionEventMapper;
import com.aipal.security.TenantContext;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class WorkflowDatabaseScenariosTest {
    BusinessDatabase db;
    WorkflowExecutionMapper mapper;
    WorkflowReliabilityService service;
    final TenantContext.Context tenant=new TenantContext.Context(1L,"alice",7L,"tenant-7",false,Set.of(),Set.of());
    @BeforeEach void setup() throws Exception {
        TenantContext.set(tenant);
        db=new BusinessDatabase(new Class<?>[]{WorkflowExecution.class,WorkflowExecutionEvent.class},WorkflowExecutionMapper.class,WorkflowExecutionEventMapper.class);
        mapper=db.mapper(WorkflowExecutionMapper.class);
        service=new WorkflowReliabilityService(mapper,db.mapper(WorkflowExecutionEventMapper.class));
    }
    @AfterEach void clear() { TenantContext.clear(); }
    void seed(String status,LocalDateTime lease) {
        WorkflowExecution e=new WorkflowExecution(); e.setExecutionId("exec"); e.setTenantId(7L); e.setStatus(status);
        e.setOwner("worker-a"); e.setLeaseUntil(lease); mapper.insert(e);
    }
    String status() { return db.jdbc.queryForObject("SELECT status FROM ai_workflow_execution",String.class); }
    LocalDateTime lease() { return db.jdbc.queryForObject("SELECT lease_until FROM ai_workflow_execution",LocalDateTime.class); }
    @Test void twoWorkersCannotBothWinATerminalTransition() throws Exception {
        seed("RUNNING",LocalDateTime.now().plusMinutes(1)); AtomicInteger cleanup=new AtomicInteger(); service.setTerminalCleanup((id,s)->cleanup.incrementAndGet());
        CountDownLatch ready=new CountDownLatch(2), go=new CountDownLatch(1);
        try (var pool=Executors.newFixedThreadPool(2)) {
            Callable<Boolean> first=()->finish("COMPLETED",ready,go), second=()->finish("FAILED",ready,go);
            Future<Boolean> a=pool.submit(first),b=pool.submit(second); assertTrue(ready.await(3,TimeUnit.SECONDS)); go.countDown();
            assertNotEquals(a.get(5,TimeUnit.SECONDS),b.get(5,TimeUnit.SECONDS));
        }
        assertEquals(1,cleanup.get()); assertEquals(1,db.jdbc.queryForObject("SELECT COUNT(*) FROM ai_workflow_execution_event WHERE event_type='FINISHED'",Integer.class));
    }
    boolean finish(String status,CountDownLatch ready,CountDownLatch go) throws Exception {
        TenantContext.set(tenant);
        try { ready.countDown(); if (!go.await(3,TimeUnit.SECONDS)) throw new TimeoutException(); return service.finishCas("exec",status,null,null); }
        finally { TenantContext.clear(); }
    }
    @ParameterizedTest @ValueSource(strings={"COMPLETED","FAILED","CANCELLED","TIMEOUT","DRY_COMPLETED","DRY_FAILED","DRY_CANCELLED"})
    void lateCompletionCannotOverwriteAnyTerminalState(String terminal) {
        seed(terminal,null); assertFalse(service.finishCas("exec","COMPLETED","late",null)); assertEquals(terminal,status());
    }
    @Test void duplicateCancellationDoesNotDuplicateTerminalCleanup() {
        seed("RUNNING",LocalDateTime.now().plusMinutes(1)); AtomicInteger cleanup=new AtomicInteger(); service.setTerminalCleanup((id,s)->cleanup.incrementAndGet());
        assertEquals("CANCELLED",service.cancelCas("exec","cancel")); assertEquals("CANCELLED",service.cancelCas("exec","retry"));
        assertEquals(1,cleanup.get()); assertNull(lease());
    }
    @ParameterizedTest @ValueSource(strings={"RUNNING","WAITING_APPROVAL","WAITING_TOOL_APPROVAL"})
    void crashedWorkersExpiredExecutionIsFailedOnce(String state) {
        seed(state,LocalDateTime.now().minusMinutes(2)); assertEquals(1,service.recoverExpiredLeases("worker lost"));
        assertEquals("FAILED",status()); assertEquals(0,service.recoverExpiredLeases("again"));
        assertEquals(1,db.jdbc.queryForObject("SELECT recover_count FROM ai_workflow_execution",Integer.class));
    }
    @Test void liveWorkerIsNotRecovered() {
        seed("RUNNING",LocalDateTime.now().plusMinutes(2)); assertEquals(0,service.recoverExpiredLeases("scan")); assertEquals("RUNNING",status());
    }
    @Test void approvalPauseAndResumeAreDurableAndIdempotent() {
        seed("RUNNING",null); assertTrue(service.markWaiting("exec","WAITING_APPROVAL","n1","approval"));
        assertFalse(service.markWaiting("exec","WAITING_APPROVAL","n1","retry")); assertEquals("WAITING_APPROVAL",status());
        assertTrue(service.resumeRunning("exec","approved")); assertFalse(service.resumeRunning("exec","again")); assertEquals("RUNNING",status());
    }
    @Test void foreignTenantCannotFinishOrCancelAnExecution() {
        seed("RUNNING",null); TenantContext.set(new TenantContext.Context(2L,"bob",8L,"tenant-8",false,Set.of(),Set.of()));
        assertFalse(service.finishCas("exec","COMPLETED",null,null)); assertThrows(IllegalArgumentException.class,()->service.cancelCas("exec","foreign"));
        assertEquals("RUNNING",status());
    }
    @Test void leaseCannotBeStolenFromALiveOwner() {
        seed("RUNNING",LocalDateTime.now().plusMinutes(2)); service.acquireLease("exec","worker-b",30);
        assertEquals("worker-a",db.jdbc.queryForObject("SELECT owner FROM ai_workflow_execution",String.class),"DEF-013");
    }
    @Test void approvalPauseContinuesRenewingItsWorkersLease() {
        seed("WAITING_APPROVAL",LocalDateTime.now().minusSeconds(1)); service.heartbeat("exec","worker-a",30);
        assertTrue(lease().isAfter(LocalDateTime.now()),"DEF-014: a live approval wait must not expire");
    }
    @Test void heartbeatByAnotherWorkerCannotRenewTheLease() {
        LocalDateTime original=LocalDateTime.now().minusSeconds(5).withNano(0); seed("RUNNING",original);
        service.heartbeat("exec","worker-b",60); assertEquals(original,lease());
    }
}
