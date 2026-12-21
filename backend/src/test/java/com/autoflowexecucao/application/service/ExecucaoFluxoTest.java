package com.autoflowexecucao.application.service;

import com.autoflowexecucao.application.exception.ApplicationException;
import com.autoflowexecucao.application.service.ExecucaoService.Ator;
import com.autoflowexecucao.application.service.ExecucaoService.ItemRequisitado;
import com.autoflowexecucao.application.service.ExecucaoService.ServicoAdicionalRequisitado;
import com.autoflowexecucao.domain.OrdemExecucao;
import com.autoflowexecucao.domain.PecaInsumo;
import com.autoflowexecucao.infrastructure.persistence.DocumentoJson;
import com.autoflowexecucao.infrastructure.persistence.InMemoryDocumentoStore;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ExecucaoFluxoTest {
    private static final Ator MECANICO = new Ator("mec-1", "MECANICO");

    private InMemoryDocumentoStore store;
    private DocumentoJson json;
    private CatalogoService catalogo;
    private ExecucaoService execucao;
    private ExecucaoComandoService comandos;
    private ObjectMapper mapper;
    private Long servicoId;
    private Long pecaId;
    private String sagaId;

    @BeforeEach
    void setUp() {
        store = new InMemoryDocumentoStore();
        mapper = Jackson2ObjectMapperBuilder.json().build();
        json = new DocumentoJson(mapper);
        Clock clock = Clock.fixed(Instant.parse("2026-12-19T12:00:00Z"), ZoneOffset.UTC);
        catalogo = new CatalogoService(store, json);
        execucao = new ExecucaoService(store, json, catalogo, new FatoOutbox(json, clock), clock);
        comandos = new ExecucaoComandoService(store, json, execucao, clock);
        servicoId = catalogo.criarServico("Troca de oleo", "desc", new BigDecimal("150.00")).id;
        pecaId = catalogo.criarPeca("Filtro", new BigDecimal("30"), 5, PecaInsumo.Tipo.PECA).id;
        sagaId = UUID.randomUUID().toString();
    }

    private String comando(String tipo, String chaveIdem, String payload) {
        return """
                {"naturezaMensagem":"command","tipoMensagem":"%s","versaoEsquema":1,"mensagemId":"%s",
                 "servicoOrigem":"atendimento","ordemServicoId":"42","correlationId":"%s","sagaId":"%s",
                 "chaveIdempotencia":"%s","payload":%s}
                """.formatted(tipo, UUID.randomUUID(), UUID.randomUUID(), sagaId, chaveIdem, payload);
    }

    private List<JsonNode> fatos() throws Exception {
        var lista = new java.util.ArrayList<JsonNode>();
        for (var d : store.listar(FatoOutbox.PK)) {
            lista.add(mapper.readTree(json.ler(d, FatoOutbox.Mensagem.class).corpo));
        }
        return lista;
    }

    private JsonNode fato(String tipo) throws Exception {
        return fatos().stream().filter(f -> f.get("tipoMensagem").asText().equals(tipo)).findFirst()
                .orElseThrow(() -> new AssertionError("fato ausente: " + tipo));
    }

    private void iniciarDiagnostico() {
        comandos.processar(comando("execution.diagnosis.start.v1", "diagnostico-inicio-42",
                "{\"diagnosticoId\":\"d-1\",\"servicoIds\":[" + servicoId + "]}"));
    }

    private void prepararCompromisso(String chave) {
        comandos.processar(comando("execution.commitment.prepare.v1", "compromisso-" + chave,
                "{\"tipoCompromisso\":\"PRINCIPAL\",\"chave\":\"" + chave + "\",\"orcamentoId\":\"o-1\","
                        + "\"versao\":1,\"servicoIds\":[" + servicoId + "]}"));
    }

    @Test
    void inicioDeDiagnosticoCriaOrdemEPublicaFatoCompativelComOAtendimento() throws Exception {
        iniciarDiagnostico();

        assertEquals("Troca de oleo", execucao.buscar(42L).servicos.get(0).nome);
        JsonNode fato = fato("execution.diagnosis.started.v1");
        assertEquals("fact", fato.get("naturezaMensagem").asText());
        assertEquals("execution", fato.get("servicoOrigem").asText());
        assertEquals("42", fato.get("ordemServicoId").asText());
        assertEquals(sagaId, fato.get("sagaId").asText());
        assertDoesNotThrow(() -> UUID.fromString(fato.get("mensagemId").asText()));
    }

    @Test
    void comandoDuplicadoPorChaveDeIdempotenciaNaoGeraNovoEfeito() throws Exception {
        iniciarDiagnostico();
        iniciarDiagnostico();

        assertEquals(1, fatos().size());
    }

    @Test
    void servicoForaDoCatalogoViraPlaceholderSemQuebrarOFluxo() {
        comandos.processar(comando("execution.diagnosis.start.v1", "k",
                "{\"diagnosticoId\":\"d\",\"servicoIds\":[999]}"));

        assertEquals(BigDecimal.ZERO, execucao.buscar(42L).servicos.get(0).valor);
    }

    @Test
    void fluxoCompletoDiagnosticoCompromissoExecucaoEEstoque() throws Exception {
        iniciarDiagnostico();
        execucao.definirItensNecessarios(42L, servicoId, List.of(new ItemRequisitado(pecaId, 2)), MECANICO);
        assertThrows(ApplicationException.class, () -> execucao.finalizarDiagnostico(42L, MECANICO));
        execucao.registrarLaudo(42L, "Oleo vencido", MECANICO);
        execucao.finalizarDiagnostico(42L, MECANICO);

        JsonNode concluido = fato("execution.diagnosis.completed.v1");
        JsonNode proposto = concluido.get("payload").get("trabalhoProposto").get(0);
        assertEquals("Troca de oleo", proposto.get("descricaoCongelada").asText());
        assertEquals(150.0, proposto.get("valorUnitarioReferencia").asDouble());

        prepararCompromisso("principal");
        PecaInsumo reservada = catalogo.buscarPeca(pecaId);
        assertEquals(2, reservada.reservado);
        assertEquals(5, reservada.quantidade);
        assertEquals(sagaId, fato("execution.commitment.prepared.v1").get("sagaId").asText());

        execucao.iniciarServico(42L, servicoId, MECANICO);
        PecaInsumo consumida = catalogo.buscarPeca(pecaId);
        assertEquals(0, consumida.reservado);
        assertEquals(3, consumida.quantidade);
        fato("execution.work.started.v1");

        execucao.finalizarServico(42L, servicoId, MECANICO);
        JsonNode fim = fato("execution.commitment.completed.v1");
        assertEquals(1, fim.get("payload").get("evidencias").size());
        assertEquals(1, catalogo.metricas().get(0).quantidadeExecucoes);
        assertEquals(OrdemExecucao.StatusCompromisso.CONCLUIDO, execucao.buscar(42L).compromissos.get(0).status);
    }

    @Test
    void estoqueInsuficienteImpedePreparoENaoRegistraInbox() {
        iniciarDiagnostico();
        execucao.definirItensNecessarios(42L, servicoId, List.of(new ItemRequisitado(pecaId, 9)), MECANICO);

        assertThrows(ApplicationException.class, () -> prepararCompromisso("principal"));

        assertEquals(0, catalogo.buscarPeca(pecaId).reservado);
        assertTrue(store.listar(ExecucaoComandoService.PK_INBOX).stream()
                .noneMatch(d -> d.sk().equals("idem:compromisso-principal")));
    }

    @Test
    void servicoSoIniciaComCompromissoPreparado() {
        iniciarDiagnostico();

        assertThrows(ApplicationException.class, () -> execucao.iniciarServico(42L, servicoId, MECANICO));
    }

    @Test
    void mecanicoDiferenteDoAtribuidoEBloqueado() {
        iniciarDiagnostico();
        execucao.atribuirMecanico(42L, "mec-9", "m@x.com");

        assertThrows(ApplicationException.class, () -> execucao.registrarLaudo(42L, "x", MECANICO));
        assertDoesNotThrow(() -> execucao.registrarLaudo(42L, "x", new Ator("admin", "ADMIN")));
    }

    @Test
    void reparoAdicionalExigeInicioEEIdempotentePorChave() throws Exception {
        Long outro = catalogo.criarServico("Alinhamento", null, new BigDecimal("80")).id;
        iniciarDiagnostico();
        var pedido = List.of(new ServicoAdicionalRequisitado(outro, List.of()));
        assertThrows(ApplicationException.class,
                () -> execucao.proporReparoAdicional(42L, pedido, "req-1", MECANICO));

        execucao.registrarLaudo(42L, "ok", MECANICO);
        execucao.finalizarDiagnostico(42L, MECANICO);
        prepararCompromisso("principal");
        execucao.iniciarServico(42L, servicoId, MECANICO);

        execucao.proporReparoAdicional(42L, pedido, "req-1", MECANICO);
        execucao.proporReparoAdicional(42L, pedido, "req-1", MECANICO);

        JsonNode fato = fato("execution.additional-work.proposed.v1");
        assertEquals("req-1", fato.get("payload").get("additionalRequestId").asText());
        assertEquals(1, fatos().stream()
                .filter(f -> f.get("tipoMensagem").asText().equals("execution.additional-work.proposed.v1")).count());
    }

    @Test
    void comandoDesconhecidoOuInvalidoNaoEConfirmado() {
        assertThrows(ExecucaoComandoService.MensagemInvalidaException.class,
                () -> comandos.processar(comando("execution.outro.v1", "k", "{}")));
        assertThrows(ExecucaoComandoService.MensagemInvalidaException.class, () -> comandos.processar("nao-json"));
    }
}
