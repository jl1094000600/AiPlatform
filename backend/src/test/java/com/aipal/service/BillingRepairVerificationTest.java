package com.aipal.service;

import com.aipal.entity.AutomationGenerationJob;
import com.aipal.entity.BillingBudget;
import com.aipal.entity.MonCallRecord;
import com.aipal.mapper.AutomationGenerationJobMapper;
import com.aipal.mapper.BillingBudgetMapper;
import com.aipal.mapper.MonCallRecordMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class BillingRepairVerificationTest {
    private final MonCallRecordMapper calls = mock(MonCallRecordMapper.class);
    private final AutomationGenerationJobMapper jobs = mock(AutomationGenerationJobMapper.class);
    private final BillingService service = new BillingService(calls, jobs, mock(BillingBudgetMapper.class));

    @BeforeAll
    static void metadata() {
        BusinessScenarioSupport.metadata(MonCallRecord.class, AutomationGenerationJob.class, BillingBudget.class);
    }

    @BeforeEach
    void emptyLedgers() {
        when(calls.selectList(any())).thenReturn(List.of());
        when(jobs.selectList(any())).thenReturn(List.of());
    }

    @Test
    void aShortHistoricalRangeMustNotBeRejectedAsAnOversizedQuery() {
        LocalDate from = LocalDate.now().minusYears(2);
        assertDoesNotThrow(() -> service.getUsage(from, from.plusDays(1), null, null, null, null, "AGENT"),
                "Query duration and record age are different; a two-day historical export remains valid");
    }

    @Test
    void aDefaultedStartMustNotBypassTheTrendRangeLimit() {
        assertThrows(IllegalArgumentException.class,
                () -> service.getCostTrends(null, LocalDate.now().plusDays(400), null, null, null, null, "AGENT"),
                "Validate the effective range after applying the six-days-ago default start");
    }

    @Test
    void aDefaultedStartAfterTheSuppliedEndMustBeRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> service.getCostTrends(null, LocalDate.now().minusDays(30), null, null, null, null, "AGENT"),
                "A default start later than the supplied end is still a reversed range");
    }
}
