package com.aipal.service;

import com.aipal.entity.*;
import com.aipal.mapper.AiOutputGovernancePolicyTemplateMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class GovernanceBusinessScenariosTest {
    final AiOutputGovernancePolicyTemplateMapper policies=mock(AiOutputGovernancePolicyTemplateMapper.class);
    final AiOutputGovernanceService service=spy(new AiOutputGovernanceService(new ObjectMapper(),policies));
    final List<AiOutputGovernanceRecord> saved=new ArrayList<>();
    @BeforeAll static void metadata() { BusinessScenarioSupport.metadata(AiOutputGovernancePolicyTemplate.class,AiOutputGovernanceRecord.class); }
    @BeforeEach void setup() {
        when(policies.selectList(any())).thenReturn(List.of());
        doAnswer(i->{saved.add(i.getArgument(0));return true;}).when(service).save(any(AiOutputGovernanceRecord.class));
    }
    AiOutputGovernancePolicyTemplate policy(String code,String severity,String detector,String config) {
        var p=new AiOutputGovernancePolicyTemplate(); p.setPolicyCode(code); p.setPolicyName(code); p.setSeverity(severity);
        p.setDetectorType(detector); p.setTargetArtifactType("ANY"); p.setConfigJson(config); p.setBlockOnMatch(1); return p;
    }
    void record() { service.recordAutomationOutput(null,null,null,"CODE",null,"dangerous secret",null,Map.of()); }
    @Test void generatedCodeAlwaysStartsPendingHumanReview() { record(); assertEquals("NEEDS_REVIEW",saved.get(0).getGovernanceStatus()); }
    @Test void matchingBlockingPolicyBlocksOutput() {
        when(policies.selectList(any())).thenReturn(List.of(policy("secret","CRITICAL","KEYWORD","{\"keywords\":[\"secret\"]}")));
        record(); assertEquals("BLOCKED",saved.get(0).getGovernanceStatus()); assertEquals("HIGH",saved.get(0).getRiskLevel());
    }
    @Test void qualityFailureIsBlockedWithoutAnyPolicyTemplate() {
        service.recordCodeQualityOutput(null,null,null,2,false,"failed"); assertEquals("BLOCKED",saved.get(0).getGovernanceStatus());
    }
    @Test void invalidPolicyJsonIsRejectedAtCreation() {
        assertThrows(IllegalArgumentException.class,()->service.createPolicyTemplate(policy("bad","MAJOR","KEYWORD","{invalid")));
        verify(policies,never()).insert(any(AiOutputGovernancePolicyTemplate.class));
    }
    @Test void laterMajorMatchCannotDowngradeACriticalFinding() {
        when(policies.selectList(any())).thenReturn(List.of(policy("critical","CRITICAL","KEYWORD","{\"keywords\":[\"secret\"]}"),
                policy("major","MAJOR","KEYWORD","{\"keywords\":[\"dangerous\"]}")));
        record(); assertEquals("HIGH",saved.get(0).getRiskLevel(),"DEF-016");
    }
    @Test void malformedBlockingRegexIsRejectedAtPolicyCreation() {
        assertThrows(IllegalArgumentException.class,()->service.createPolicyTemplate(policy("broken","CRITICAL","REGEX","{\"pattern\":\"[\"}")),"DEF-017");
    }
    @Test void unknownDetectorCannotSilentlyDisableABlockingPolicy() {
        assertThrows(IllegalArgumentException.class,()->service.createPolicyTemplate(policy("broken","CRITICAL","TYPO","{}")),"DEF-017");
    }
}
