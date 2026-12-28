package com.autoflowexecucao.infrastructure.messaging;

import com.autoflowexecucao.application.service.FatoOutbox;
import com.autoflowexecucao.infrastructure.persistence.DocumentoJson;
import com.autoflowexecucao.infrastructure.persistence.InMemoryDocumentoStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ExecucaoOutboxPublisherTest {
    private InMemoryDocumentoStore store;
    private DocumentoJson json;
    private SqsClient sqs;
    private Clock clock;

    @BeforeEach
    void setUp() {
        store = new InMemoryDocumentoStore();
        json = new DocumentoJson(Jackson2ObjectMapperBuilder.json().build());
        sqs = mock(SqsClient.class);
        clock = Clock.fixed(Instant.parse("2026-12-19T12:00:00Z"), ZoneOffset.UTC);
        store.gravar(List.of(new FatoOutbox(json, clock).fato("execution.diagnosis.started.v1", 42L, null, null,
                null, "k", Map.of())));
    }

    private ExecucaoOutboxPublisher publisher(boolean enabled) {
        return new ExecucaoOutboxPublisher(store, json, sqs, clock, enabled, "http://sqs/atendimento-events");
    }

    @Test
    void enviaEMarcaComoPublicadoSomenteAposConfirmacao() {
        publisher(true).publicar();

        verify(sqs).sendMessage(any(SendMessageRequest.class));
        assertTrue(store.pendentes("9999", 10).isEmpty());
    }

    @Test
    void falhaDeEnvioMantemPendenteComBackoff() {
        when(sqs.sendMessage(any(SendMessageRequest.class))).thenThrow(new RuntimeException("sqs fora"));

        publisher(true).publicar();

        assertEquals(1, store.pendentes("9999", 10).size());
        assertTrue(store.pendentes(clock.instant().toString(), 10).isEmpty());
        var mensagem = json.ler(store.listar(FatoOutbox.PK).get(0), FatoOutbox.Mensagem.class);
        assertEquals(1, mensagem.tentativas);
    }

    @Test
    void desabilitadoNaoEnvia() {
        publisher(false).publicar();

        verifyNoInteractions(sqs);
    }
}
