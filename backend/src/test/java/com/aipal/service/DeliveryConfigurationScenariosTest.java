package com.aipal.service;

import com.aipal.dto.*;
import com.aipal.entity.*;
import com.aipal.mapper.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class DeliveryConfigurationScenariosTest {
    final AutomationDeployProfileMapper profiles=mock(AutomationDeployProfileMapper.class);
    final AutomationDeployProfileService delivery=new AutomationDeployProfileService(profiles,new ObjectMapper());
    final CodeQualityStandardMapper standards=mock(CodeQualityStandardMapper.class);
    final CodeQualityRuleMapper rules=mock(CodeQualityRuleMapper.class);
    final CodeQualityService quality=new CodeQualityService(standards,rules,mock(AutomationCodeQualityRunMapper.class),
            mock(AutomationCodeQualityIssueMapper.class),mock(AutomationCodeQualityEvidenceMapper.class),mock(ModelGateway.class));
    @BeforeAll static void metadata() { BusinessScenarioSupport.metadata(AutomationDeployProfile.class,CodeQualityStandard.class,CodeQualityRule.class); }
    AutomationDeployProfileRequest profile() {
        var p=new AutomationDeployProfileRequest();p.setProfileName("release");p.setDeployType("JENKINS");p.setJenkinsConfig("{\"apiToken\":\"test-only-secret\"}");return p;
    }
    @Test void managementResponseMasksJenkinsCredentials() {
        var result=delivery.create(profile());assertFalse(result.getJenkinsConfig().contains("test-only-secret"));assertTrue(result.getJenkinsConfig().contains("******"));
    }
    @Test void immutableExecutionSnapshotContainsActualCredentialsButManagementReadDoesNot() {
        var old=new AutomationDeployProfile();old.setId(1L);old.setStatus(1);old.setJenkinsConfig("{\"apiToken\":\"test-only-secret\"}");
        when(profiles.selectById(1L)).thenReturn(old);
        assertTrue(delivery.requireEnabledSnapshot(1L).contains("test-only-secret"));assertFalse(delivery.get(1L).getJenkinsConfig().contains("test-only-secret"));
    }
    @Test void editingMaskedCredentialPreservesOriginalSecret() {
        var old=new AutomationDeployProfile();old.setId(1L);old.setJenkinsConfig("{\"apiToken\":\"test-only-secret\"}");when(profiles.selectById(1L)).thenReturn(old);
        var request=profile();request.setJenkinsConfig("{\"apiToken\":\"******\"}");delivery.update(1L,request);
        assertTrue(old.getJenkinsConfig().contains("test-only-secret"));
    }
    @ParameterizedTest @ValueSource(ints={0,9,7201})
    void deploymentTimeoutIsValidatedBeforePersisting(int seconds) {
        var p=profile();p.setTimeoutSeconds(seconds);assertThrows(IllegalArgumentException.class,()->delivery.create(p));verifyNoInteractions(profiles);
    }
    @Test void disabledProfileCannotBeSnapshottedForANewRun() {
        var old=new AutomationDeployProfile();old.setStatus(0);when(profiles.selectById(1L)).thenReturn(old);
        assertThrows(IllegalArgumentException.class,()->delivery.requireEnabledSnapshot(1L));
    }
    @Test void corruptSnapshotDoesNotFallBackToDefaultDeployment() {
        assertThrows(IllegalStateException.class,()->delivery.readSnapshot("{bad"));
    }
    @Test void qualityGateRequiresExistingEnabledStandard() {
        assertThrows(IllegalArgumentException.class,()->quality.requireEnabledStandardSnapshot(null));
        var standard=new CodeQualityStandard();standard.setStatus(0);when(standards.selectById(1L)).thenReturn(standard);
        assertThrows(IllegalArgumentException.class,()->quality.requireEnabledStandardSnapshot(1L));
    }
    @Test void malformedQualityGateCannotBeSaved() {
        var request=new CodeQualityStandardRequest();request.setStandardName("gate");request.setGateConfig("{bad");
        assertThrows(IllegalArgumentException.class,()->quality.createStandard(request));verifyNoInteractions(standards,rules);
    }
    @Test void blankDisabledRuleDoesNotCrashStandardCreation() {
        var standard=new CodeQualityStandard();standard.setId(1L);when(standards.selectById(1L)).thenReturn(standard);
        when(standards.insert(any(CodeQualityStandard.class))).thenAnswer(i->{((CodeQualityStandard)i.getArgument(0)).setId(1L);return 1;});
        var rule=new CodeQualityRuleRequest();rule.setEnabled(false);
        var request=new CodeQualityStandardRequest();request.setStandardName("gate");request.setRules(List.of(rule));
        assertDoesNotThrow(()->quality.createStandard(request),"DEF-018: disabled rules pass validation but crash at title.trim()");
    }
}
