package com.aipal.service;

import com.aipal.entity.*;
import com.aipal.mapper.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class BillingBusinessScenariosTest {
    final MonCallRecordMapper calls = mock(MonCallRecordMapper.class);
    final AutomationGenerationJobMapper jobs = mock(AutomationGenerationJobMapper.class);
    final BillingBudgetMapper budgets = mock(BillingBudgetMapper.class);
    final BillingService service = new BillingService(calls, jobs, budgets);

    @BeforeAll static void metadata() {
        BusinessScenarioSupport.metadata(MonCallRecord.class, AutomationGenerationJob.class, BillingBudget.class);
    }
    @BeforeEach void empty() {
        when(calls.selectList(any())).thenReturn(List.of());
        when(jobs.selectList(any())).thenReturn(List.of());
    }
    Map<String,Object> usage(String source) { return service.getUsage(null,null,null,null,null,null,source); }
    MonCallRecord call(int input, int output) {
        MonCallRecord r = new MonCallRecord(); r.setUserId(7L); r.setUsername("alice");
        r.setInputTokens(input); r.setOutputTokens(output); r.setSuccess(1);
        r.setCreateTime(LocalDateTime.of(2026,10,31,10,0)); return r;
    }
    AutomationGenerationJob job(int tokens) {
        AutomationGenerationJob j = new AutomationGenerationJob(); j.setTotalTokens(tokens);
        j.setRequestUserId("7"); j.setCreateTime(LocalDateTime.of(2026,10,31,11,0)); return j;
    }
    @Test void emptyAccountHasZeroCostAndNoRecords() {
        var u=usage(null); assertEquals(0L,u.get("totalTokens")); assertEquals(new BigDecimal("0.0000"),u.get("totalCost"));
        assertEquals(List.of(),u.get("records"));
    }
    @Test void sumsAgentAndPipelineTokensWithoutDoubleCounting() {
        when(calls.selectList(any())).thenReturn(List.of(call(20,30)));
        when(jobs.selectList(any())).thenReturn(List.of(job(100),job(0)));
        var u=usage(null); assertEquals(150L,u.get("totalTokens")); assertEquals(2L,u.get("totalCalls"));
        assertEquals(50L,u.get("agentTokens")); assertEquals(100L,u.get("pipelineTokens"));
        assertEquals(new BigDecimal("0.0015"),u.get("totalCost"));
    }
    @Test void explicitTotalTakesPrecedenceOverInputOutputEstimate() {
        var r=call(500,500); r.setTotalTokens(12); when(calls.selectList(any())).thenReturn(List.of(r));
        assertEquals(12L,usage("AGENT").get("totalTokens"));
    }
    @Test void agentFilterDoesNotIncludePipelineUsage() {
        service.getUsage(null,null,3L,null,null,null,null); verifyNoInteractions(jobs);
    }
    @Test void sourceFilterOnlyReadsTheRequestedLedger() {
        usage("PIPELINE"); verifyNoInteractions(calls);
    }
    @Test void trendsIncludeDaysWithoutUsage() {
        var r=service.getCostTrends(LocalDate.of(2026,10,29),LocalDate.of(2026,10,31),null,null,null,null,null);
        assertEquals(3,((List<?>)r.get("records")).size());
    }
    @Test void reversedDateRangeIsRejectedInsteadOfReturningAnEmptySuccess() {
        assertThrows(IllegalArgumentException.class,()->service.getCostTrends(LocalDate.of(2026,10,31),LocalDate.of(2026,10,1),null,null,null,null,null),"DEF-007");
    }
    @Test void budgetsApplyDocumentedDefaults() {
        when(budgets.insert(any(BillingBudget.class))).thenReturn(1);
        BillingBudget b=new BillingBudget(); assertTrue(service.saveBudget(b));
        assertEquals(1,b.getStatus()); assertEquals(new BigDecimal("80"),b.getAlertThreshold());
    }
    @ParameterizedTest @ValueSource(strings={"bad-source","ALLL"})
    void unknownLedgerSourceCannotSilentlyBroadenTheQuery(String source) {
        assertThrows(IllegalArgumentException.class,()->usage(source),"DEF-007");
    }
    @Test void billExportQuotesCommasQuotesAndNewlines() {
        var r=call(1,1); r.setUsername("Alice, \"Ops\"\nTeam"); when(calls.selectList(any())).thenReturn(List.of(r));
        String csv=new String(service.exportBill(null,null,null,null,null,null,"AGENT"), StandardCharsets.UTF_8);
        assertTrue(csv.contains("\"Alice, \"\"Ops\"\"\nTeam\""),"DEF-008: RFC 4180 quoting is required");
    }
}
