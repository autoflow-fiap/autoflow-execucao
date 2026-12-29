package com.autoflowexecucao.application.service;

import com.autoflowexecucao.application.exception.ApplicationException;
import com.autoflowexecucao.domain.OrdemExecucao;
import com.autoflowexecucao.infrastructure.persistence.DocumentoJson;
import com.autoflowexecucao.infrastructure.persistence.DocumentoStore.Operacao;
import com.autoflowexecucao.infrastructure.persistence.InMemoryDocumentoStore;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ExecucaoFase4ServiceTest {
    private final UUID osId = UUID.randomUUID();
    private final UUID branchId = UUID.randomUUID();
    private final UUID diagnosisId = UUID.randomUUID();
    private InMemoryDocumentoStore store;
    private DocumentoJson json;
    private ExecucaoService execution;
    private ExecucaoFase4Service service;

    @BeforeEach
    void setUp() {
        ObjectMapper mapper = Jackson2ObjectMapperBuilder.json().build();
        json = new DocumentoJson(mapper);
        store = new InMemoryDocumentoStore();
        Clock clock = Clock.fixed(Instant.parse("2026-12-21T12:00:00Z"), ZoneOffset.UTC);
        execution = new ExecucaoService(store, json,
                new CatalogoService(store, json), new FatoOutbox(json, clock), clock);
        service = new ExecucaoFase4Service(store, json, execution);

        var identity = Map.of("localOsId", 10L, "filialId", branchId.toString(),
                "diagnosticoId", diagnosisId.toString(), "causaId", UUID.randomUUID().toString());
        OrdemExecucao order = new OrdemExecucao();
        order.ordemServicoId = 10L;
        order.diagnosticoId = diagnosisId.toString();
        order.sagaId = UUID.randomUUID().toString();
        order.correlationId = UUID.randomUUID().toString();
        order.mecanicoId = "mechanic-1";
        store.gravar(List.of(
                com.autoflowexecucao.infrastructure.persistence.DocumentoStore.Operacao.criar(
                        ExecucaoComandoService.PK_INTEGRATION_ORDER, osId.toString(), json.escrever(identity)),
                com.autoflowexecucao.infrastructure.persistence.DocumentoStore.Operacao.criar(
                        ExecucaoService.pkOs(10L), "ORDEM", json.escrever(order))));
    }

    @Test
    void diagnosisCompletionIsIdempotentAndRejectsBodyReuse() {
        var first = complete("f4-diagnosis-completion-key-01", "Ignition fault");
        var retry = complete("f4-diagnosis-completion-key-01", "Ignition fault");

        assertFalse(first.replayed());
        assertTrue(retry.replayed());
        assertEquals(first.order().laudo, retry.order().laudo);
        assertEquals(1, store.listar("OUTBOX").size());
        assertThrows(ApplicationException.class,
                () -> complete("f4-diagnosis-completion-key-01", "Changed findings"));
    }

    @Test
    void assignedMechanicCannotCompleteAnotherMechanicsOrder() {
        ApplicationException error = assertThrows(ApplicationException.class,
                () -> service.concluirDiagnostico(osId, branchId, diagnosisId, "Ignition fault",
                        proposedWork(), "f4-diagnosis-completion-key-02",
                        new ExecucaoService.Ator("mechanic-2", "MECANICO")));

        assertEquals(ApplicationException.ErrorType.FORBIDDEN, error.type());
        assertTrue(store.listar("OUTBOX").isEmpty());
        assertTrue(store.listar("REST_IDEMPOTENCY").isEmpty());
    }

    @Test
    void rejectsBranchAndDiagnosisThatDoNotMatchPersistedIntegrationIdentity() {
        ApplicationException branchError = assertThrows(ApplicationException.class,
                () -> service.concluirDiagnostico(osId, UUID.randomUUID(), diagnosisId, "Ignition fault",
                        proposedWork(), "f4-diagnosis-completion-key-03",
                        new ExecucaoService.Ator("mechanic-1", "MECANICO")));
        ApplicationException diagnosisError = assertThrows(ApplicationException.class,
                () -> service.concluirDiagnostico(osId, branchId, UUID.randomUUID(), "Ignition fault",
                        proposedWork(), "f4-diagnosis-completion-key-04",
                        new ExecucaoService.Ator("mechanic-1", "MECANICO")));

        assertEquals(ApplicationException.ErrorType.CONFLICT, branchError.type());
        assertEquals(ApplicationException.ErrorType.CONFLICT, diagnosisError.type());
        assertTrue(store.listar("OUTBOX").isEmpty());
    }

    @Test
    void rejectsMissingOrOutOfRangeIdempotencyKeys() {
        assertThrows(ApplicationException.class, () -> service.concluirDiagnostico(osId, branchId, diagnosisId,
                "Ignition fault", proposedWork(), null, new ExecucaoService.Ator("mechanic-1", "MECANICO")));
        assertThrows(ApplicationException.class, () -> service.concluirDiagnostico(osId, branchId, diagnosisId,
                "Ignition fault", proposedWork(), "short", new ExecucaoService.Ator("mechanic-1", "MECANICO")));
        assertThrows(ApplicationException.class, () -> service.concluirDiagnostico(osId, branchId, diagnosisId,
                "Ignition fault", proposedWork(), "x".repeat(129),
                new ExecucaoService.Ator("mechanic-1", "MECANICO")));
        assertTrue(store.listar("OUTBOX").isEmpty());
    }

    @Test
    void rejectsDifferentDiagnosisPersistedInsideTheLocalExecutionOrder() {
        var document = store.buscar(ExecucaoService.pkOs(10L), "ORDEM").orElseThrow();
        OrdemExecucao order = json.ler(document, OrdemExecucao.class);
        order.diagnosticoId = UUID.randomUUID().toString();
        store.gravar(List.of(Operacao.substituir(ExecucaoService.pkOs(10L), "ORDEM", json.escrever(order),
                document.versao())));

        ApplicationException error = assertThrows(ApplicationException.class,
                () -> service.concluirDiagnostico(osId, branchId, diagnosisId, "Ignition fault",
                        proposedWork(), "f4-diagnosis-completion-key-05",
                        new ExecucaoService.Ator("mechanic-1", "MECANICO")));

        assertEquals(ApplicationException.ErrorType.CONFLICT, error.type());
        assertTrue(store.listar("OUTBOX").isEmpty());
    }

    @Test
    void refusesSecondCompletionWithNewKeyAfterDiagnosisWasFinalized() {
        complete("f4-diagnosis-completion-key-06", "Ignition fault");

        ApplicationException error = assertThrows(ApplicationException.class,
                () -> complete("f4-diagnosis-completion-key-07", "Another report"));

        assertEquals(ApplicationException.ErrorType.CONFLICT, error.type());
        assertEquals(1, store.listar("OUTBOX").size());
    }

    private ExecucaoService.DiagnosisCompletion complete(String key, String findings) {
        return service.concluirDiagnostico(osId, branchId, diagnosisId, findings,
                proposedWork(), key, new ExecucaoService.Ator("mechanic-1", "MECANICO"));
    }

    private static List<Map<String, Object>> proposedWork() {
        return List.of(Map.of("itemCatalogoId", "a9f61a9b-0313-45a2-a81d-070d39da32a2",
                "descricaoCongelada", "Diagnosis and ignition repair", "quantidade", BigDecimal.ONE,
                "valorUnitarioReferencia", "428.00", "moeda", "BRL"));
    }
}
