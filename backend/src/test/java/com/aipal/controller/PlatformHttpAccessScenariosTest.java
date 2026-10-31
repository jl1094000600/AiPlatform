package com.aipal.controller;

import com.aipal.common.BizException;
import com.aipal.common.GlobalExceptionHandler;
import com.aipal.config.InterceptorConfig;
import com.aipal.config.JwtConfig;
import com.aipal.entity.SysTenant;
import com.aipal.mapper.SysAuditLogMapper;
import com.aipal.security.PermissionAspect;
import com.aipal.security.RequirePermission;
import com.aipal.security.TenantContext;
import com.aipal.security.TenantTaskRunner;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;

import java.lang.reflect.InvocationTargetException;
import java.util.*;
import java.util.stream.Stream;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Every platform REST controller is registered with the production JWT interceptor
 * and permission aspect. Services are mocks: this proves access gates, not business E2E.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class PlatformHttpAccessScenariosTest {
    MockMvc mvc;
    RequestMappingHandlerMapping mappings;
    final List<Object> dependencies=new ArrayList<>();
    @BeforeAll void setup() throws Exception {
        var scanner=new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(RestController.class));
        List<Object> controllers=new ArrayList<>();
        for(var bean:scanner.findCandidateComponents("com.aipal.controller")) {
            Class<?> type=Class.forName(bean.getBeanClassName());
            var constructor=Arrays.stream(type.getConstructors()).max(Comparator.comparingInt(c->c.getParameterCount())).orElseThrow();
            Object[] parameters=Arrays.stream(constructor.getParameterTypes()).map(t->{Object dependency=mock(t);dependencies.add(dependency);return dependency;}).toArray();
            Object target=constructor.newInstance(parameters);
            AspectJProxyFactory proxy=new AspectJProxyFactory(target);proxy.setProxyTargetClass(true);
            proxy.addAspect(new PermissionAspect(mock(SysAuditLogMapper.class),new MockHttpServletRequest()));
            controllers.add(proxy.getProxy());
        }
        assertEquals(52,controllers.size(),"Review the business catalog when adding a controller");
        JwtConfig jwt=new JwtConfig();ReflectionTestUtils.setField(jwt,"secret","platform-http-test-only-signing-key-2026-10-31");
        ReflectionTestUtils.setField(jwt,"expiration",60000L);jwt.validateConfiguration();
        TenantTaskRunner tenants=mock(TenantTaskRunner.class);SysTenant tenant=new SysTenant();tenant.setId(7L);tenant.setTenantCode("tenant-7");
        when(tenants.requireActiveTenant("tenant-7")).thenReturn(tenant);
        mvc=MockMvcBuilders.standaloneSetup(controllers.toArray()).addInterceptors(new InterceptorConfig(jwt,tenants))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        mappings=mvc.getDispatcherServlet().getWebApplicationContext().getBean(RequestMappingHandlerMapping.class);
    }
    @AfterAll void clear() { TenantContext.clear(); }
    @Test void scenarioInventoryMatchesActualRegisteredHttpRoutes() throws Exception {
        var recorded=new com.fasterxml.jackson.databind.ObjectMapper().readTree(java.nio.file.Path.of("..","testing","endpoint-inventory.json").toFile());
        Set<String> expected=new TreeSet<>(),actual=new TreeSet<>();
        recorded.forEach(item->expected.add(item.path("method").asText()+" "+item.path("path").asText()));
        mappings.getHandlerMethods().forEach((info,handler)->info.getPatternValues().forEach(path->{
            info.getMethodsCondition().getMethods().forEach(method->actual.add(method.name()+" "+path));
        }));
        Set<String> missing=new TreeSet<>(actual);missing.removeAll(expected);
        Set<String> stale=new TreeSet<>(expected);stale.removeAll(actual);
        assertTrue(missing.isEmpty()&&stale.isEmpty(),"Missing from catalog: "+missing+"; stale inventory: "+stale);
    }
    boolean publicRoute(String method,String path) {
        return path.equals("/api/v1/auth/login")||path.equals("/api/v1/heartbeat/report")
                ||path.equals("/api/v1/registry/agents")&&method.equals("POST");
    }
    Stream<Arguments> protectedRoutes() {
        return mappings.getHandlerMethods().entrySet().stream().flatMap(entry->entry.getKey().getPatternValues().stream().flatMap(pattern->{
            var declared=entry.getKey().getMethodsCondition().getMethods();
            var methods=declared.isEmpty()?List.of("GET"):declared.stream().map(Enum::name).toList();
            return methods.stream().filter(method->!publicRoute(method,pattern)).map(method->Arguments.of(entry.getKey(),method,pattern));
        }));
    }
    @ParameterizedTest(name="{index}: {1} {2}") @MethodSource("protectedRoutes")
    void everyProtectedRouteRejectsMissingAndInvalidJwt(RequestMappingInfo info,String method,String pattern) throws Exception {
                String path=pattern.replaceAll("\\{[^}]+}","1").replace("**","sample").replace("*","sample");
                String contentType=info.getConsumesCondition().getConsumableMediaTypes().stream().findFirst().map(Object::toString).orElse("application/json");
                for(String token:List.of("","invalid-jwt")) {
                    MockHttpServletRequestBuilder request=contentType.startsWith("multipart/")
                            ?multipart(HttpMethod.valueOf(method),path).file("file","test".getBytes())
                            :request(HttpMethod.valueOf(method),path).contentType(contentType).content("{}");
                    if(!token.isEmpty())request.header("Authorization","Bearer "+token);
                    mvc.perform(request).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(401));
                    assertNull(TenantContext.get(),"Rejected requests must not leave tenant context behind");
                }
                verifyNoInteractions(dependencies.toArray());
    }
    Stream<HandlerMethod> permissionHandlers() {
        return mappings.getHandlerMethods().values().stream().map(HandlerMethod::createWithResolvedBean).distinct().filter(handler->permission(handler)!=null);
    }
    @ParameterizedTest(name="{index}: {0}") @MethodSource("permissionHandlers")
    void everyDeclaredPermissionDeniesAnUnprivilegedCallerBeforeBusinessCode(HandlerMethod handler) {
            TenantContext.set(new TenantContext.Context(1L,"viewer",7L,"tenant-7",false,Set.of(),Set.of()));
            try {
                Object[] args=Arrays.stream(handler.getMethod().getParameterTypes()).map(t->t==int.class?1:t==long.class?1L:t==boolean.class?false:null).toArray();
                InvocationTargetException ex=assertThrows(InvocationTargetException.class,()->handler.getMethod().invoke(handler.getBean(),args));
                assertInstanceOf(BizException.class,ex.getCause());assertEquals(403,((BizException)ex.getCause()).getCode());
                verifyNoInteractions(dependencies.toArray());
            } finally { TenantContext.clear(); }
    }
    RequirePermission permission(HandlerMethod handler) {
        RequirePermission method=handler.getMethodAnnotation(RequirePermission.class);
        return method==null?handler.getBeanType().getAnnotation(RequirePermission.class):method;
    }
}
