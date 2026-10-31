package com.aipal.service.memory;

import com.aipal.entity.AiMemoryPolicy;
import com.aipal.mapper.AiMemoryPolicyMapper;
import com.aipal.security.TenantContext;
import com.aipal.service.BusinessScenarioSupport;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MemoryPolicyBusinessScenariosTest {
    final AiMemoryPolicyMapper mapper=mock(AiMemoryPolicyMapper.class);
    final MemoryAccessScopeResolver access=mock(MemoryAccessScopeResolver.class);
    final MemoryPolicyService service=new MemoryPolicyService(mapper,access);
    @BeforeAll static void metadata() { BusinessScenarioSupport.metadata(AiMemoryPolicy.class); }
    @BeforeEach void setup() {
        TenantContext.set(new TenantContext.Context(1L,"alice",7L,"tenant-7",false,Set.of(),Set.of("memory:policy")));
        when(access.resolve(null)).thenReturn(new MemoryAccessScope(7L,1L,"alice",null,Set.of("USER"),true,false));
    }
    @AfterEach void clear() { TenantContext.clear(); }
    @Test void absentPolicyUsesConservativeDefaults() {
        var p=service.resolveEffectivePolicy("untrusted-project"); assertEquals(7L,p.getTenantId()); assertEquals("AUDIT",p.getRecallMode());
        assertEquals(0,p.getVectorEnabled()); assertEquals("tenant:7",p.getScopeKey()); assertEquals(180,p.getRetentionDays());
    }
    @Test void callerSuppliedTenantCannotOverrideTrustedTenant() {
        var p=new AiMemoryPolicy(); p.setTenantId(99L); service.save(p); assertEquals(7L,p.getTenantId()); assertEquals(1,p.getPolicyVersion());
    }
    @Test void negativeBudgetsFallBackAndExplicitZeroIsPreserved() {
        var p=new AiMemoryPolicy(); p.setSessionTokenBudget(-1); p.setWorkingTokenBudget(0); service.save(p);
        assertEquals(800,p.getSessionTokenBudget()); assertEquals(0,p.getWorkingTokenBudget());
    }
    @Test void disabledProjectPolicyFallsBackToTenantPolicy() {
        when(access.resolve(null)).thenReturn(new MemoryAccessScope(7L,1L,"alice","project-a",Set.of("PROJECT"),false,true));
        AiMemoryPolicy tenant=new AiMemoryPolicy(); tenant.setPolicyVersion(3);
        when(mapper.selectOne(any())).thenReturn(null,tenant); assertSame(tenant,service.resolveEffectivePolicy("forged"));
    }
    @Test void updateIncrementsExistingVersion() {
        var old=new AiMemoryPolicy(); old.setPolicyVersion(4); when(mapper.selectById(2L)).thenReturn(old);
        var change=new AiMemoryPolicy(); change.setId(2L); service.save(change); assertEquals(5,change.getPolicyVersion());
    }
    @ParameterizedTest @ValueSource(strings={"INVALID","READ_ALL_WITHOUT_AUTHORIZATION"})
    void invalidRecallModeIsRejected(String mode) {
        var p=new AiMemoryPolicy(); p.setRecallMode(mode);
        assertThrows(IllegalArgumentException.class,()->service.save(p),"DEF-011"); verify(mapper,never()).insert(any(AiMemoryPolicy.class));
    }
    @Test void unknownScopeTypeCannotCreateAnUnresolvablePolicy() {
        var p=new AiMemoryPolicy(); p.setScopeType("UNKNOWN");
        assertThrows(IllegalArgumentException.class,()->service.save(p),"DEF-011: unknown scope type");
        verify(mapper,never()).insert(any(AiMemoryPolicy.class));
    }
}
