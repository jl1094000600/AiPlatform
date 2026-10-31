package com.aipal.service;

import com.aipal.dto.RagIngestionRequest;
import com.aipal.entity.AiModel;
import com.aipal.entity.RagIngestionRecord;
import com.aipal.mapper.*;
import com.fasterxml.jackson.databind.*;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Local HTTP protocol tests, not evidence of a real model or Chroma deployment. */
class RagBusinessScenariosTest {
    final RagIngestionRecordMapper records=mock(RagIngestionRecordMapper.class);
    final AiModelMapper models=mock(AiModelMapper.class);
    final ObjectMapper json=new ObjectMapper();
    final RagService service=new RagService(records,models,new RagChunker(),new RagHybridChunker(new RagChunker(),json,mock(ModelGateway.class)),json);
    HttpServer server;
    String base;
    String embeddingResponse="{\"data\":[{\"embedding\":[1.0,2.0]}]}";
    boolean addFails;
    final List<JsonNode> vectorWrites=new ArrayList<>();
    @BeforeEach void setup() throws Exception {
        server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/",exchange->{
            String path=exchange.getRequestURI().getPath(); String body="{}"; int status=200;
            if (path.endsWith("/embeddings")) body=embeddingResponse;
            else if (path.endsWith("/collections")) body="{\"id\":\"collection-1\",\"name\":\"knowledge\"}";
            else if (path.endsWith("/add")) {
                vectorWrites.add(json.readTree(exchange.getRequestBody())); if (addFails) { status=503; body="unavailable"; }
            }
            byte[] bytes=body.getBytes(StandardCharsets.UTF_8); exchange.getResponseHeaders().set("Content-Type","application/json");
            exchange.sendResponseHeaders(status,bytes.length); exchange.getResponseBody().write(bytes); exchange.close();
        });
        server.start(); base="http://127.0.0.1:"+server.getAddress().getPort();
        AiModel model=new AiModel(); model.setId(1L); model.setStatus(1); model.setModelCode("embed"); model.setEndpoint(base+"/v1");
        when(models.selectById(1L)).thenReturn(model);
        when(records.insert(any(RagIngestionRecord.class))).thenAnswer(i->{ ((RagIngestionRecord)i.getArgument(0)).setId(42L); return 1; });
    }
    @AfterEach void stop() { if(server!=null)server.stop(0); }
    RagIngestionRequest request() {
        var r=new RagIngestionRequest(); r.setCollectionName("knowledge"); r.setEmbeddingModelId(1L); r.setContent("A complete document."); r.setChromaUrl(base); return r;
    }
    @ParameterizedTest @ValueSource(strings={"collection","model","content","tooLong","smallChunk","largeChunk","negativeOverlap","largeOverlap","mode"})
    void invalidIngestionNeverWritesADurableRecord(String field) {
        var r=request(); switch(field) {
            case "collection"->r.setCollectionName("../bad"); case "model"->r.setEmbeddingModelId(null); case "content"->r.setContent(" ");
            case "tooLong"->r.setContent("a".repeat(200001)); case "smallChunk"->r.setChunkSize(99); case "largeChunk"->r.setChunkSize(4001);
            case "negativeOverlap"->r.setChunkOverlap(-1); case "largeOverlap"->r.setChunkOverlap(800); case "mode"->r.setChunkMode("UNKNOWN");
        }
        assertThrows(IllegalArgumentException.class,()->service.ingest(r)); verify(records,never()).insert(any(RagIngestionRecord.class));
    }
    @Test void successfulIngestionPersistsSuccessAndAlignedVectors() {
        var result=service.ingest(request()); assertEquals("SUCCESS",result.getRecord().getStatus());
        assertEquals(1,vectorWrites.size()); assertEquals(vectorWrites.get(0).path("documents").size(),vectorWrites.get(0).path("embeddings").size());
    }
    @Test void vectorStoreFailurePersistsFailedInsteadOfSuccess() {
        addFails=true; assertThrows(IllegalStateException.class,()->service.ingest(request()));
        verify(records).updateById(argThat((RagIngestionRecord r)->"FAILED".equals(r.getStatus())&&r.getErrorMessage()!=null));
    }
    @ParameterizedTest @ValueSource(strings={"{}","{\"data\":[]}","{\"data\":[{\"embedding\":[]}]}","not-json"})
    void malformedEmbeddingResponseFailsBeforeAnyVectorWrite(String body) {
        embeddingResponse=body; assertThrows(IllegalStateException.class,()->service.ingest(request())); assertTrue(vectorWrites.isEmpty());
    }
    @Test void nonnumericEmbeddingValuesAreRejectedInsteadOfConvertedToZero() {
        embeddingResponse="{\"data\":[{\"embedding\":[\"not-a-number\",null]}]}";
        assertThrows(IllegalStateException.class,()->service.ingest(request()),"DEF-015"); assertTrue(vectorWrites.isEmpty());
    }
    @ParameterizedTest @ValueSource(strings={"../other","x/y","x\\y",""})
    void collectionTraversalIsRejectedBeforeHttpAccess(String collection) {
        assertThrows(IllegalArgumentException.class,()->service.listChromaDocuments(base,collection,20,0));
    }
}
