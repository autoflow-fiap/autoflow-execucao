package com.autoflowexecucao.application.service;

import com.autoflowexecucao.application.exception.ApplicationException;
import com.autoflowexecucao.infrastructure.persistence.DocumentoJson;
import com.autoflowexecucao.infrastructure.persistence.InMemoryDocumentoStore;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.stream.Stream;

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
    void reconheceReenvioIdenticoSemRepetirEfeito() {
        String mensagemId = UUID.randomUUID().toString();
        String corpo = envelope(mensagemId, "primeira");

        assertTrue(comandos.processar(corpo));
        assertTrue(comandos.processar(corpo));

        assertEquals(2, store.listar(ExecucaoComandoService.PK_INBOX).size());
        assertEquals(1, store.listar("OUTBOX").size());
    }

    @Test
    void rejeitaMesmoMessageIdComConteudoDiferente() {
        String mensagemId = UUID.randomUUID().toString();

        assertTrue(comandos.processar(envelope(mensagemId, "primeira")));

        assertThrows(ExecucaoComandoService.MensagemInvalidaException.class,
                () -> comandos.processar(envelope(mensagemId, "segunda")));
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

    @Test
    void comandoCriaIdentidadeLocalOrdemOutboxEInboxAtomicos() {
        UUID osId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        UUID diagnosisId = UUID.randomUUID();
        String corpo = envelopeComIdentidade(UUID.randomUUID(), osId, branchId, diagnosisId,
                "diagnosis-start-key-01");

        assertTrue(comandos.processar(corpo));
        assertTrue(comandos.processar(corpo));

        assertTrue(store.buscar(ExecucaoComandoService.PK_INTEGRATION_ORDER, osId.toString()).isPresent());
        assertTrue(store.buscar(ExecucaoService.pkOs(1L), "ORDEM").isPresent());
        assertEquals(1, store.listar("OUTBOX").size());
        assertEquals(2, store.listar(ExecucaoComandoService.PK_INBOX).size());
    }

    @Test
    void comandoReconheceChaveIdempotenteComOutroIdDeMensagem() {
        UUID osId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        UUID diagnosisId = UUID.randomUUID();
        String chave = "diagnosis-start-key-02";
        assertTrue(comandos.processar(envelopeComIdentidade(UUID.randomUUID(), osId, branchId, diagnosisId, chave)));

        assertTrue(comandos.processar(envelopeComIdentidade(UUID.randomUUID(), osId, branchId, diagnosisId, chave)));

        assertEquals(1, store.listar("OUTBOX").size());
        assertEquals(2, store.listar(ExecucaoComandoService.PK_INBOX).size());
    }

    @Test
    void rejeitaChaveIdempotenteReutilizadaParaOutroDiagnostico() {
        UUID osId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        String chave = "diagnosis-start-key-03";
        assertTrue(comandos.processar(envelopeComIdentidade(UUID.randomUUID(), osId, branchId,
                UUID.randomUUID(), chave)));

        assertMensagemInvalida(envelopeComIdentidade(UUID.randomUUID(), osId, branchId,
                UUID.randomUUID(), chave));
        assertEquals(1, store.listar("OUTBOX").size());
    }

    @Test
    void comandoComIdentidadeExistenteNaoDuplicaInicio() {
        UUID osId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        UUID diagnosisId = UUID.randomUUID();
        assertTrue(comandos.processar(envelopeComIdentidade(UUID.randomUUID(), osId, branchId, diagnosisId,
                "diagnosis-start-key-04")));

        assertTrue(comandos.processar(envelopeComIdentidade(UUID.randomUUID(), osId, branchId, diagnosisId,
                "diagnosis-start-key-05")));

        assertEquals(1, store.listar("OUTBOX").size());
        assertEquals(4, store.listar(ExecucaoComandoService.PK_INBOX).size());
    }

    @Test
    void comandoRejeitaFilialDiferenteDaIdentidadePersistida() {
        UUID osId = UUID.randomUUID();
        UUID diagnosisId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        assertTrue(comandos.processar(envelopeComIdentidade(UUID.randomUUID(), osId, branchId, diagnosisId,
                "diagnosis-start-key-06")));

        assertMensagemInvalida(envelopeComIdentidade(UUID.randomUUID(), osId, UUID.randomUUID(), diagnosisId,
                "diagnosis-start-key-07"));
        assertEquals(1, store.listar("OUTBOX").size());
    }

    @ParameterizedTest
    @MethodSource("envelopesDeComandoInvalidos")
    void rejeitaEnvelopeForaDoContrato(String corpo) {
        assertMensagemInvalida(corpo);
    }

    private static Stream<String> envelopesDeComandoInvalidos() {
        UUID messageId = UUID.randomUUID();
        UUID osId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        UUID diagnosisId = UUID.randomUUID();
        String base = envelopeComIdentidade(messageId, osId, branchId, diagnosisId, "diagnosis-start-key-08");
        return Stream.of(
                base.replace("\"tipoMensagem\": \"execution.diagnosis.start.v1\"",
                        "\"tipoMensagem\": \"execution.other.v1\""),
                base.replace("\"naturezaMensagem\": \"command\"", "\"naturezaMensagem\": \"fact\""),
                base.replace("\"versaoEsquema\": 1", "\"versaoEsquema\": 2"),
                base.replace("\"servicoOrigem\": \"atendimento\"", "\"servicoOrigem\": \"billing\""),
                base.replace("\"tipoAgregado\": \"serviceOrder\"", "\"tipoAgregado\": \"quote\""),
                base.replace("\"versaoAgregado\": 1", "\"versaoAgregado\": 0"),
                base.replace("\"sequenciaPublicacao\": 1", "\"sequenciaPublicacao\": 0"),
                base.replace("diagnosis-start-key-08", "short"),
                base.replace("diagnosis-start-key-08", "x".repeat(129)),
                base.replace("2026-12-21T12:00:00Z", "not-an-instant"),
                base.replace(diagnosisId.toString(), "invalid-diagnosis-id"));
    }

    private static String envelopeComIdentidade(UUID messageId, UUID osId, UUID branchId, UUID diagnosisId, String key) {
        return """
                {
                  "naturezaMensagem": "command",
                  "tipoMensagem": "execution.diagnosis.start.v1",
                  "versaoEsquema": 1,
                  "servicoOrigem": "atendimento",
                  "tipoAgregado": "serviceOrder",
                  "idMensagem": "%s",
                  "ordemServicoId": "%s",
                  "filialId": "%s",
                  "correlationId": "%s",
                  "idCausadora": "%s",
                  "idSaga": "%s",
                  "idAgregado": "%s",
                  "versaoAgregado": 1,
                  "sequenciaPublicacao": 1,
                  "chaveIdempotencia": "%s",
                  "ocorridoEm": "2026-12-21T12:00:00Z",
                  "dados": {"diagnosticoId": "%s"}
                }
                """.formatted(messageId, osId, branchId, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                osId, key, diagnosisId);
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
