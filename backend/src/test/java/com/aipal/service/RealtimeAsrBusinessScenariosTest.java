package com.aipal.service;

import com.aipal.security.TenantContext;
import org.junit.jupiter.api.*;
import org.springframework.test.util.ReflectionTestUtils;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class RealtimeAsrBusinessScenariosTest {
    RealtimeAsrSessionService service;
    @BeforeEach void setup() {
        service=new RealtimeAsrSessionService(); ReflectionTestUtils.setField(service,"sessionTtlSeconds",120L);
        ReflectionTestUtils.setField(service,"sampleRate",16000); ReflectionTestUtils.setField(service,"format","pcm_s16le");
        TenantContext.set(new TenantContext.Context(1L,"alice",7L,"tenant-7",false,Set.of(),Set.of()));
    }
    @AfterEach void clear() { TenantContext.clear(); }
    @Test void unauthenticatedCallerCannotCreateTicket() { TenantContext.clear(); assertThrows(IllegalStateException.class,service::createSession); }
    @Test void ticketContainsAudioContractAndBoundIdentity() {
        var r=service.createSession(); assertEquals(16000,r.getSampleRate()); assertEquals("pcm_s16le",r.getFormat());
        assertEquals(7L,service.requireSession(r.getSessionId(),r.getToken()).context().tenantId());
        assertTrue(r.getToken().length()>=40); assertEquals(120L,r.getExpiresInSeconds());
    }
    @Test void everyTicketHasIndependentCredentials() {
        var a=service.createSession(); var b=service.createSession(); assertNotEquals(a.getSessionId(),b.getSessionId()); assertNotEquals(a.getToken(),b.getToken());
        assertThrows(IllegalArgumentException.class,()->service.requireSession(a.getSessionId(),b.getToken()));
    }
    @Test void missingOrWrongTokenIsRejected() {
        var r=service.createSession(); assertThrows(IllegalArgumentException.class,()->service.requireSession(r.getSessionId(),null));
        assertThrows(IllegalArgumentException.class,()->service.requireSession(r.getSessionId(),"wrong"));
    }
    @Test void removeInvalidatesTicketAndIsIdempotent() {
        var r=service.createSession(); service.remove(r.getSessionId()); service.remove(r.getSessionId()); service.remove(null);
        assertThrows(IllegalArgumentException.class,()->service.requireSession(r.getSessionId(),r.getToken()));
    }
    @Test @SuppressWarnings("unchecked") void expiredTicketCannotBeUsed() {
        var r=service.createSession(); var map=(Map<String,RealtimeAsrSessionService.SessionTicket>)ReflectionTestUtils.getField(service,"sessions");
        map.put(r.getSessionId(),new RealtimeAsrSessionService.SessionTicket(r.getSessionId(),r.getToken(),TenantContext.get(),Instant.now().minusSeconds(1)));
        assertThrows(IllegalArgumentException.class,()->service.requireSession(r.getSessionId(),r.getToken())); assertTrue(map.isEmpty());
    }
    @Test void invalidSessionIdIsAControlledClientError() {
        assertThrows(IllegalArgumentException.class,()->service.requireSession(null,"token"),"DEF-010: null must not escape as NPE");
    }
}
