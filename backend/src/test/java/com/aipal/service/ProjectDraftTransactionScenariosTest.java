package com.aipal.service;

import com.aipal.common.BizException;
import com.aipal.dto.ProjectTaskDraftDtos.*;
import com.aipal.entity.AgentRun;
import com.aipal.entity.ProjectTaskDraft;
import com.aipal.mapper.ProjectTaskDraftMapper;
import com.aipal.security.TenantContext;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.AdditionalAnswers.delegatesTo;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Real SQL and Spring transaction rollback. Runtime is a transaction-joined DB substitute. */
class ProjectDraftTransactionScenariosTest {
    ProjectCollaborationDatabaseFixture db;
    AgentRunService runtime;
    ProjectTaskDraftService service;
    Long draftId;
    @BeforeEach void setup() throws Exception {
        db=new ProjectCollaborationDatabaseFixture(); runtime=mock(AgentRunService.class);
        when(runtime.createOrReuse(any())).thenAnswer(i->{
            if(db.count("agent_run")==0)db.seedRun(11,TenantContext.tenantId(),"project-a");
            AgentRun r=new AgentRun();r.setId(11L);r.setStatus("QUEUED");return r;
        });
        AgentRun r=new AgentRun();r.setId(11L);r.setStatus("QUEUED");when(runtime.get(11L)).thenReturn(r);
        service=db.transactional(new ProjectTaskDraftService(db.memory,db.mapper(ProjectTaskDraftMapper.class),runtime,db.assignments));
        draftId=service.create("project-a",new CreateTaskDraftRequest("deliver","summary",3L,2L,"MANUAL",null,"create-key")).id();
    }
    @AfterEach void clear() { TenantContext.clear(); }
    ConfirmTaskDraftRequest request() { return new ConfirmTaskDraftRequest(3L,2L,0,"confirm-key"); }
    @Test void confirmationCommitsRunBothAssignmentsEventsAndAudits() {
        var result=service.confirm("project-a",draftId,request());
        assertEquals("CONFIRMED",result.draft().status()); assertEquals(1,db.count("agent_run"));
        assertEquals(2,db.count("project_assignment")); assertEquals(2,db.count("project_assignment_event")); assertEquals(2,db.count("sys_audit_log"));
    }
    @Test void responseLostThenRetriedDoesNotDuplicateAnything() {
        var first=service.confirm("project-a",draftId,request()); var retry=service.confirm("project-a",draftId,request());
        assertEquals(first.runId(),retry.runId()); assertEquals(1,db.count("agent_run")); assertEquals(2,db.count("project_assignment"));
        assertEquals(2,db.count("project_assignment_event")); verify(runtime,times(1)).createOrReuse(any());
    }
    @ParameterizedTest @ValueSource(strings={"event","audit","secondAssignment"})
    void anyDownstreamWriteFailureRollsBackRunDraftAndBothAssignments(String failure) {
        switch(failure) {
            case "event"->db.jdbc.execute("ALTER TABLE project_assignment_event ADD CONSTRAINT fail_event CHECK (event_type <> 'ASSIGNED')");
            case "audit"->db.jdbc.execute("ALTER TABLE sys_audit_log ADD CONSTRAINT fail_audit CHECK (result <> 1)");
            case "secondAssignment"->db.jdbc.execute("ALTER TABLE project_assignment ADD CONSTRAINT fail_second CHECK (target_type <> 'AGENT_RUN')");
        }
        assertThrows(RuntimeException.class,()->service.confirm("project-a",draftId,request())); assertRolledBack();
    }
    @Test @SuppressWarnings("unchecked") void losingTheDraftCasRollsBackTheAlreadyCreatedRun() {
        ProjectTaskDraftMapper mapper=mock(ProjectTaskDraftMapper.class,delegatesTo(db.mapper(ProjectTaskDraftMapper.class)));
        doReturn(0).when(mapper).update(isNull(),any(Wrapper.class));
        service=db.transactional(new ProjectTaskDraftService(db.memory,mapper,runtime,db.assignments));
        assertEquals(409,assertThrows(BizException.class,()->service.confirm("project-a",draftId,request())).getCode()); assertRolledBack();
    }
    @Test void cancelledDraftCannotCreateARun() {
        service.cancel("project-a",draftId,new CancelTaskDraftRequest(0,"cancel"));
        assertThrows(BizException.class,()->service.confirm("project-a",draftId,request())); assertEquals(0,db.count("agent_run"));
        verify(runtime,never()).createOrReuse(any());
    }
    @Test void removedMemberCannotConfirmAPreviouslyVisibleDraft() {
        db.jdbc.update("UPDATE ai_memory_project_member SET status='INACTIVE' WHERE user_id=1");
        assertThrows(BizException.class,()->service.confirm("project-a",draftId,request())); assertRolledBack();
    }
    void assertRolledBack() {
        assertEquals("DRAFT",db.jdbc.queryForObject("SELECT status FROM project_task_draft WHERE id=?",String.class,draftId));
        assertNull(db.jdbc.queryForObject("SELECT confirmed_run_id FROM project_task_draft WHERE id=?",Long.class,draftId));
        assertEquals(0,db.count("agent_run")); assertEquals(0,db.count("project_assignment"));
        assertEquals(0,db.count("project_assignment_event")); assertEquals(0,db.count("sys_audit_log"));
    }
}
