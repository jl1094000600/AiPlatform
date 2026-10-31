package com.aipal.service;

import com.aipal.entity.*;
import com.aipal.mapper.*;
import org.junit.jupiter.api.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PromptBusinessScenariosTest {
    final PromptEngineeringPromptMapper prompts=mock(PromptEngineeringPromptMapper.class);
    final PromptEngineeringVersionMapper versions=mock(PromptEngineeringVersionMapper.class);
    final PromptEngineeringTestCaseMapper cases=mock(PromptEngineeringTestCaseMapper.class);
    final PromptEngineeringEvalRunMapper evaluations=mock(PromptEngineeringEvalRunMapper.class);
    final PromptEngineeringEvalResultMapper results=mock(PromptEngineeringEvalResultMapper.class);
    final PromptEngineeringOptimizeRunMapper optimizations=mock(PromptEngineeringOptimizeRunMapper.class);
    final AiAgentMapper agents=mock(AiAgentMapper.class);
    final AiModelMapper models=mock(AiModelMapper.class);
    final AgentRuntimeConfigService runtime=mock(AgentRuntimeConfigService.class);
    final ChatModelService chat=mock(ChatModelService.class);
    final PromptEngineeringService service=new PromptEngineeringService(prompts,versions,cases,evaluations,results,optimizations,agents,models,runtime,chat);
    PromptEngineeringPrompt prompt;
    @BeforeAll static void metadata() { BusinessScenarioSupport.metadata(PromptEngineeringPrompt.class,PromptEngineeringVersion.class,PromptEngineeringTestCase.class); }
    @BeforeEach void seed() {
        prompt=new PromptEngineeringPrompt(); prompt.setId(1L); prompt.setAgentId(3L); prompt.setStatus(1);
        when(prompts.selectById(1L)).thenReturn(prompt); when(versions.selectList(any())).thenReturn(List.of());
        AiAgent agent=new AiAgent(); agent.setId(3L); when(agents.selectById(3L)).thenReturn(agent);
    }
    @Test void creatingPromptRequiresAnExistingAgent() {
        assertThrows(IllegalArgumentException.class,()->service.createPrompt(new PromptEngineeringPrompt()));
        verify(prompts,never()).insert(any(PromptEngineeringPrompt.class));
    }
    @Test void publishedEnabledPromptCannotBeDeleted() {
        prompt.setPublishedVersionId(4L); assertThrows(IllegalStateException.class,()->service.deletePrompt(1L));
        verify(prompts,never()).deleteById(anyLong());
    }
    @Test void newVersionIsDraftAndIncrementsHighestVersion() {
        var old=new PromptEngineeringVersion(); old.setVersionNo(4); when(versions.selectList(any())).thenReturn(List.of(old));
        var created=service.createVersion(1L,new PromptEngineeringVersion());
        assertEquals(5,created.getVersionNo()); assertEquals("DRAFT",created.getStatus());
    }
    @Test void testCaseRejectsMalformedInputJsonBeforeWriting() {
        var request=new PromptEngineeringTestCase(); request.setCaseName("sample"); request.setInputJson("{bad");
        assertThrows(IllegalArgumentException.class,()->service.createTestCase(1L,request));
        verify(cases,never()).insert(any(PromptEngineeringTestCase.class));
    }
    @Test void publishingArchivesPriorVersionAndAttachesRuntimePrompt() {
        var next=new PromptEngineeringVersion(); next.setId(5L); next.setPromptId(1L); next.setSystemPrompt("system");
        var old=new PromptEngineeringVersion(); old.setId(4L); old.setPromptId(1L); old.setStatus("PUBLISHED");
        when(versions.selectById(5L)).thenReturn(next); when(versions.selectList(any())).thenReturn(List.of(old));
        service.publish(5L); assertEquals("ARCHIVED",old.getStatus()); assertEquals("PUBLISHED",next.getStatus());
        assertEquals(5L,prompt.getPublishedVersionId()); verify(runtime).attachPrompt(3L,1L,5L,"system",null);
    }
    @Test void evaluationWithoutEnabledCasesCreatesNoRun() {
        var v=new PromptEngineeringVersion(); v.setPromptId(1L); when(versions.selectById(5L)).thenReturn(v);
        when(cases.selectList(any())).thenReturn(List.of());
        assertThrows(IllegalArgumentException.class,()->service.evaluate(5L,null)); verifyNoInteractions(evaluations,chat);
    }
    @Test void updateCannotUseAnotherPromptsTestCaseId() {
        var foreign=new PromptEngineeringTestCase(); foreign.setId(8L); foreign.setPromptId(99L);
        when(cases.selectById(8L)).thenReturn(foreign);
        var change=new PromptEngineeringTestCase(); change.setCaseName("replace foreign case"); change.setInputJson("{}");
        assertThrows(IllegalArgumentException.class,()->service.updateTestCase(1L,8L,change),"DEF-009");
        verify(cases,never()).updateById(any(PromptEngineeringTestCase.class));
    }
    @Test void deleteCannotUseAnotherPromptsTestCaseId() {
        var foreign=new PromptEngineeringTestCase(); foreign.setId(8L); foreign.setPromptId(99L);
        when(cases.selectById(8L)).thenReturn(foreign);
        assertThrows(IllegalArgumentException.class,()->service.deleteTestCase(1L,8L),"DEF-009");
        verify(cases,never()).deleteById(anyLong());
    }
}
