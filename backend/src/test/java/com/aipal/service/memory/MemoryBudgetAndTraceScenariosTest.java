package com.aipal.service.memory;

import com.aipal.entity.AiMemoryItem;
import com.aipal.entity.AiMemoryRecallTrace;
import com.aipal.mapper.AiMemoryRecallTraceMapper;
import com.aipal.security.TenantContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import java.util.List;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MemoryBudgetAndTraceScenariosTest {
    final MemoryBudgetAllocator allocator=new MemoryBudgetAllocator();
    @AfterEach void clear() { TenantContext.clear(); }
    MemoryRecallCandidate candidate(long id,int tokens) {
        var m=new AiMemoryItem();m.setId(id);m.setContent("private body must not enter trace");m.setMemoryCode("M"+id);
        return new MemoryRecallCandidate(m,1.0,tokens,"CANDIDATE");
    }
    @Test void selectionRespectsBudgetAndKeepsRankOrder() {
        var r=allocator.allocate(List.of(candidate(1,8),candidate(2,20),candidate(3,2)),10);
        assertEquals(List.of(1L,3L),r.accepted().stream().map(c->c.memory().getId()).toList());assertEquals(10,r.tokenCount());
        assertEquals("TOKEN_BUDGET_EXCEEDED",r.rejected().get(0).reason());
    }
    @Test void zeroBudgetNeverInjectsNonemptyMemory() {
        var r=allocator.allocate(List.of(candidate(1,1)),0);assertTrue(r.accepted().isEmpty());assertEquals(0,r.tokenCount());
    }
    @ParameterizedTest @ValueSource(ints={-1,-100})
    void invalidNegativeBudgetCannotProduceNegativeTokenAccounting(int budget) {
        assertEquals(0,allocator.allocate(List.of(),budget).tokenCount(),"DEF-019");
    }
    @Test void traceContainsReferencesAndDecisionButNeverMemoryBody() {
        TenantContext.set(new TenantContext.Context(1L,"alice",7L,"tenant-7",false,Set.of(),Set.of()));
        var mapper=mock(AiMemoryRecallTraceMapper.class);var service=new MemoryTraceService(mapper,new ObjectMapper());
        service.record("trace",new MemoryRecallRequest(1L,"project-a","summary"),"AUDIT",1,List.of(candidate(1,5)),List.of(),0,1);
        var capture=ArgumentCaptor.forClass(AiMemoryRecallTrace.class);verify(mapper).insert(capture.capture());
        assertEquals(7L,capture.getValue().getTenantId());assertFalse(capture.getValue().getCandidatesJson().contains("private body"));
        assertTrue(capture.getValue().getCandidatesJson().contains("memoryId"));
    }
    @Test void traceCannotBeWrittenWithoutTenantIdentity() {
        var mapper=mock(AiMemoryRecallTraceMapper.class);var service=new MemoryTraceService(mapper,new ObjectMapper());
        assertThrows(IllegalStateException.class,()->service.record("trace",new MemoryRecallRequest(1L,null,"summary"),"AUDIT",1,List.of(),List.of(),0,1));
        verifyNoInteractions(mapper);
    }
}
