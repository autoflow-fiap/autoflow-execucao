package com.autoflowexecucao.application.service;

import com.autoflowexecucao.application.exception.ApplicationException;
import com.autoflowexecucao.infrastructure.persistence.DocumentoJson;
import com.autoflowexecucao.infrastructure.persistence.InMemoryDocumentoStore;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ExecucaoComandoServiceTest {
    private InMemoryDocumentoStore store;
    private ExecucaoComandoService comandos;

    @BeforeEach
    void setUp() {
        ObjectMapper mapper = Jackson2ObjectMapperBuilder.json().build();
        DocumentoJson json = new DocumentoJson(mapper);
        store = new InMemoryDocumentoStore();
        Clock clock = Clock.fixed(Instant.parse("2026-12-21T12:00:00Z"), ZoneOffset.UTC);
        CatalogoService catalogo = new CatalogoService(store, json);
        ExecucaoService execucao = new ExecucaoService(store, json, catalogo, new FatoOutbox(json, clock), clock);
        comandos = new ExecucaoComandoService(store, json, execucao, clock);
    }

    @Test
    void aceitaReenvioPeloMesmoIdMesmoComOutraChaveDeIdempotencia() {
        String mensagemId = UUID.randomUUID().toString();

        assertTrue(comandos.processar(envelope(mensagemId, "primeira")));
        assertTrue(comandos.processar(envelope(mensagemId, "segunda")));

        assertEquals(2, store.listar(ExecucaoComandoService.PK_INBOX).size());
        assertFalse(store.buscar(ExecucaoComandoService.PK_INBOX, "idem:segunda").isPresent());
    }

    @Test
    void usaMensagemIdComoChaveQuandoChaveDeIdempotenciaNaoForInformada() {
        String mensagemId = UUID.randomUUID().toString();
        String corpo = """
                {
                  "tipoMensagem": "execution.diagnosis.start.v1",
                  "mensagemId": "%s",
                  "ordemServicoId": "10",
                  "payload": {"diagnosticoId": "d-10", "servicoIds": []}
                }
                """.formatted(mensagemId);

        assertTrue(comandos.processar(corpo));
        assertTrue(store.buscar(ExecucaoComandoService.PK_INBOX, "idem:" + mensagemId).isPresent());
    }

    @Test
    void rejeitaCamposObrigatoriosEUuidsOuOrdemServicoInvalidos() {
        assertMensagemInvalida(envelope(UUID.randomUUID().toString(), "k").replace(
                "\"tipoMensagem\":\"execution.diagnosis.start.v1\"", "\"tipoMensagem\":\"\""));
        assertMensagemInvalida(envelope("uuid-invalido", "k"));
        assertMensagemInvalida(envelope(UUID.randomUUID().toString(), "k")
                .replace("\"ordemServicoId\":\"10\"", "\"ordemServicoId\":\"invalida\""));
        assertMensagemInvalida("""
                {"tipoMensagem":"execution.diagnosis.start.v1","mensagemId":"%s",
                 "ordemServicoId":"10","payload":{}}
                """.formatted(UUID.randomUUID()));
    }

    @Test
    void rejeitaListaDeServicosAusenteOuNaoArray() {
        String base = """
                {"tipoMensagem":"execution.diagnosis.start.v1","mensagemId":"%s",
                 "ordemServicoId":"10","payload":{"diagnosticoId":"d-10","servicoIds":%s}}
                """;

        ApplicationException semCampo = assertThrows(ApplicationException.class,
                () -> comandos.processar(base.formatted(UUID.randomUUID(), "null")));
        ApplicationException naoArray = assertThrows(ApplicationException.class,
                () -> comandos.processar(base.formatted(UUID.randomUUID(), "\"1\"")));

        assertEquals(ApplicationException.ErrorType.BAD_REQUEST, semCampo.type());
        assertEquals(ApplicationException.ErrorType.BAD_REQUEST, naoArray.type());
    }

    @Test
    void rejeitaCompromissoSemChave() {
        String comando = """
                {"tipoMensagem":"execution.commitment.prepare.v1","mensagemId":"%s",
                 "ordemServicoId":"10","chaveIdempotencia":"c",
                 "payload":{"tipoCompromisso":"PRINCIPAL","servicoIds":[]}}
                """.formatted(UUID.randomUUID());

        assertMensagemInvalida(comando);
    }

    private static String envelope(String mensagemId, String chaveIdempotencia) {
        return """
                {"tipoMensagem":"execution.diagnosis.start.v1","mensagemId":"%s",
                 "ordemServicoId":"10","chaveIdempotencia":"%s",
                 "payload":{"diagnosticoId":"d-10","servicoIds":[]}}
                """.formatted(mensagemId, chaveIdempotencia);
    }

    private void assertMensagemInvalida(String corpo) {
        assertThrows(ExecucaoComandoService.MensagemInvalidaException.class,
                () -> comandos.processar(corpo));
    }
}
