package com.autoflowexecucao.application.service;

import com.autoflowexecucao.application.exception.ApplicationException;
import com.autoflowexecucao.domain.MetricaServico;
import com.autoflowexecucao.domain.OrdemExecucao;
import com.autoflowexecucao.domain.OrdemExecucao.Compromisso;
import com.autoflowexecucao.domain.OrdemExecucao.ItemNecessario;
import com.autoflowexecucao.domain.OrdemExecucao.ServicoExecucao;
import com.autoflowexecucao.domain.OrdemExecucao.StatusCompromisso;
import com.autoflowexecucao.domain.OrdemExecucao.StatusDiagnostico;
import com.autoflowexecucao.domain.OrdemExecucao.StatusServico;
import com.autoflowexecucao.domain.PecaInsumo;
import com.autoflowexecucao.domain.Servico;
import com.autoflowexecucao.infrastructure.persistence.DocumentoJson;
import com.autoflowexecucao.infrastructure.persistence.DocumentoStore;
import com.autoflowexecucao.infrastructure.persistence.DocumentoStore.Documento;
import com.autoflowexecucao.infrastructure.persistence.DocumentoStore.Operacao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Fluxo de execucao: diagnostico, reserva/consumo de estoque, trabalhos e propostas adicionais.
 * Os metodos {@code planejar*} apenas montam as operacoes; quem chama grava tudo em uma unica transacao
 * (junto do registro de inbox, no caso de comandos).
 */
@Service
public class ExecucaoService {
    private static final Logger log = LoggerFactory.getLogger(ExecucaoService.class);
    public static final String TIPO_PRINCIPAL = "PRINCIPAL";
    public static final String TIPO_ADICIONAL = "ADICIONAL";

    public record Ator(String id, String papel) {
    }

    public record DiagnosisCompletion(OrdemExecucao order, boolean replayed) {
    }

    public record ItemRequisitado(Long pecaInsumoId, int quantidade) {
    }

    public record ServicoAdicionalRequisitado(Long servicoId, List<ItemRequisitado> itens) {
    }

    public record Contexto(String sagaId, String correlationId, String causaId) {
    }

    private record Versionado<T>(T valor, long versao) {
    }

    private final DocumentoStore store;
    private final DocumentoJson json;
    private final CatalogoService catalogo;
    private final FatoOutbox outbox;
    private final Clock clock;

    public ExecucaoService(DocumentoStore store, DocumentoJson json, CatalogoService catalogo, FatoOutbox outbox,
                           Clock clock) {
        this.store = store;
        this.json = json;
        this.catalogo = catalogo;
        this.outbox = outbox;
        this.clock = clock;
    }

    static String pkOs(Long osId) {
        return "OS#" + osId;
    }

    // ---------- consultas ----------

    public OrdemExecucao buscar(Long osId) {
        return carregar(osId).valor();
    }

    private Versionado<OrdemExecucao> carregar(Long osId) {
        Documento documento = store.buscar(pkOs(osId), "ORDEM").orElseThrow(
                () -> ApplicationException.notFound("Ordem de servico " + osId + " sem execucao iniciada"));
        return new Versionado<>(json.ler(documento, OrdemExecucao.class), documento.versao());
    }

    // ---------- comandos vindos de execution-commands ----------

    public List<Operacao> planejarInicioDiagnostico(Long osId, String diagnosticoId, List<Long> servicoIds,
                                                    Contexto contexto) {
        if (store.buscar(pkOs(osId), "ORDEM").isPresent()) {
            log.info("Diagnostico da OS {} ja iniciado; comando ignorado", osId);
            return List.of();
        }
        var ordem = new OrdemExecucao();
        ordem.ordemServicoId = osId;
        ordem.diagnosticoId = diagnosticoId;
        ordem.sagaId = contexto.sagaId();
        ordem.correlationId = contexto.correlationId();
        ordem.diagnosticoIniciadoEm = clock.instant();
        for (Long servicoId : servicoIds) adicionarServico(ordem, servicoId, false);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("diagnosticoId", diagnosticoId);
        payload.put("servicoIds", servicoIds);
        return List.of(
                Operacao.criar(pkOs(osId), "ORDEM", json.escrever(ordem)),
                outbox.fato("execution.diagnosis.started.v1", osId, contexto.sagaId(), contexto.correlationId(),
                        contexto.causaId(), "execution.diagnosis.started:" + osId, payload));
    }

    public List<Operacao> planejarInicioDiagnosticoFase4(Long osId, String diagnosticoId, Contexto contexto,
                                                         UUID publicOsId, UUID filialId) {
        if (store.buscar(pkOs(osId), "ORDEM").isPresent()) {
            log.info("Diagnostico da OS {} ja iniciado; comando ignorado", osId);
            return List.of();
        }
        var ordem = new OrdemExecucao();
        ordem.ordemServicoId = osId;
        ordem.osId = publicOsId;
        ordem.filialId = filialId;
        ordem.diagnosticoId = diagnosticoId;
        ordem.sagaId = contexto.sagaId();
        ordem.correlationId = contexto.correlationId();
        ordem.diagnosticoIniciadoEm = clock.instant();
        List<Operacao> operacoes = new ArrayList<>();
        Map<String, Object> dados = Map.of("diagnosticoId", diagnosticoId, "revisaoDiagnostico", 1,
                "iniciadoEm", clock.instant().toString());
        operacoes.add(Operacao.criar(pkOs(osId), "ORDEM", json.escrever(ordem)));
        operacoes.add(outbox.fatoFase4("execution.diagnosis.started.v1", publicOsId,
                filialId, contexto.sagaId(), contexto.correlationId(), contexto.causaId(), "diagnosis",
                UUID.fromString(diagnosticoId), 1, 1, "diagnosis-started:" + diagnosticoId, dados));
        return operacoes;
    }

    public DiagnosisCompletion concluirDiagnosticoFase4(Long localOsId, UUID publicOsId, UUID filialId,
                                                  UUID diagnosisId, String findings,
                                                  List<Map<String, Object>> trabalhoProposto,
                                                  String causaId, String idempotencyKey,
                                                  String requestHash, Ator ator) {
        var carregada = carregar(localOsId);
        OrdemExecucao ordem = carregada.valor();
        exigirMecanico(ordem, ator);
        if (!diagnosisId.toString().equals(ordem.diagnosticoId)) {
            throw ApplicationException.conflict("diagnosisId não corresponde ao diagnóstico persistido");
        }
        String idempotencySk = "diagnosis-completion:" + publicOsId + ":" + idempotencyKey;
        var previous = store.buscar("REST_IDEMPOTENCY", idempotencySk);
        if (previous.isPresent()) {
            return new DiagnosisCompletion(resultadoIdempotente(previous.get().json(), requestHash), true);
        }
        if (ordem.statusDiagnostico == StatusDiagnostico.FINALIZADO) {
            throw ApplicationException.conflict("Diagnóstico já finalizado");
        }
        Instant concluidoEm = clock.instant();
        ordem.laudo = findings;
        ordem.statusDiagnostico = StatusDiagnostico.FINALIZADO;
        ordem.diagnosticoFinalizadoEm = concluidoEm;
        List<ServicoExecucao> trabalhos = montarTrabalhosFase4(diagnosisId, trabalhoProposto);
        ordem.servicos.addAll(trabalhos);
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("diagnosticoId", ordem.diagnosticoId);
        dados.put("revisaoDiagnostico", 1);
        dados.put("referenciaLaudo", diagnosisId.toString());
        dados.put("constatacoes", findings);
        dados.put("trabalhoProposto", trabalhoProposto);
        dados.put("concluidoEm", concluidoEm.toString());
        var fato = outbox.fatoFase4("execution.diagnosis.completed.v1", publicOsId, filialId, ordem.sagaId,
                ordem.correlationId, causaId, "diagnosis", UUID.fromString(ordem.diagnosticoId), 2, 2,
                "diagnosis-completed:" + ordem.diagnosticoId + ":1", dados);
        Map<String, Object> registro = new LinkedHashMap<>();
        registro.put("requestHash", requestHash);
        registro.put("response", ordem);
        try {
            salvar(localOsId, carregada, List.of(fato,
                    Operacao.criar("REST_IDEMPOTENCY", idempotencySk, json.escrever(registro))));
        } catch (com.autoflowexecucao.infrastructure.persistence.ConflitoDeVersaoException exception) {
            var winner = store.buscar("REST_IDEMPOTENCY", idempotencySk);
            if (winner.isPresent()) {
                return new DiagnosisCompletion(resultadoIdempotente(winner.get().json(), requestHash), true);
            }
            throw exception;
        }
        return new DiagnosisCompletion(ordem, false);
    }

    private List<ServicoExecucao> montarTrabalhosFase4(UUID diagnosisId, List<Map<String, Object>> linhas) {
        List<ServicoExecucao> trabalhos = new ArrayList<>();
        for (int index = 0; index < linhas.size(); index++) {
            Map<String, Object> linha = linhas.get(index);
            String catalogItemId = String.valueOf(linha.get("itemCatalogoId"));
            UUID.fromString(catalogItemId);
            BigDecimal quantidade = new BigDecimal(String.valueOf(linha.get("quantidade")));
            if (quantidade.signum() <= 0) throw ApplicationException.badRequest("Quantidade de trabalho deve ser positiva");
            String itemId = idItemTrabalho(diagnosisId, catalogItemId, index).toString();
            var trabalho = new ServicoExecucao();
            trabalho.servicoId = store.proximoId("fase4-work-item");
            trabalho.idItemTrabalho = itemId;
            trabalho.itemCatalogoId = catalogItemId;
            trabalho.quantidade = quantidade;
            trabalho.nome = String.valueOf(linha.get("descricaoCongelada"));
            trabalho.valor = new BigDecimal(String.valueOf(linha.get("valorUnitarioReferencia")));
            trabalhos.add(trabalho);
        }
        return trabalhos;
    }

    public static UUID idItemTrabalho(UUID diagnosisId, String catalogItemId, int index) {
        String key = "work-item:" + diagnosisId + ":" + catalogItemId + ":" + index;
        return UUID.nameUUIDFromBytes(key.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private OrdemExecucao resultadoIdempotente(String savedJson, String requestHash) {
        try {
            var saved = json.mapper().readTree(savedJson);
            if (!requestHash.equals(saved.path("requestHash").asText())) {
                throw ApplicationException.conflict("Idempotency-Key reutilizada com corpo diferente");
            }
            return json.mapper().treeToValue(saved.path("response"), OrdemExecucao.class);
        } catch (com.fasterxml.jackson.core.JsonProcessingException exception) {
            throw new IllegalStateException("Registro de idempotência inválido", exception);
        }
    }

    public List<Operacao> planejarPreparoCompromisso(Long osId, String tipo, String chave, String orcamentoId,
                                                     Integer versao, List<Long> servicoIds, Contexto contexto) {
        if (chave == null || chave.isBlank()) throw ApplicationException.badRequest("chave do compromisso ausente");
        String tipoNormalizado = TIPO_ADICIONAL.equalsIgnoreCase(tipo) ? TIPO_ADICIONAL : TIPO_PRINCIPAL;
        var carregada = carregar(osId);
        OrdemExecucao ordem = carregada.valor();
        if (ordem.compromisso(chave) != null) {
            log.info("Compromisso {} da OS {} ja preparado; comando ignorado", chave, osId);
            return List.of();
        }
        var compromisso = new Compromisso();
        compromisso.chave = chave;
        compromisso.tipo = tipoNormalizado;
        compromisso.sagaId = contexto.sagaId();
        compromisso.orcamentoId = orcamentoId;
        compromisso.versao = versao;
        compromisso.servicoIds = new ArrayList<>(servicoIds);

        List<ServicoExecucao> alvo = new ArrayList<>();
        for (Long servicoId : servicoIds) {
            ServicoExecucao servico = ordem.servicos.stream().filter(s -> s.servicoId.equals(servicoId))
                    .findFirst().orElse(null);
            if (servico == null) servico = adicionarServico(ordem, servicoId, TIPO_ADICIONAL.equals(tipoNormalizado));
            if (servico.compromissoChave != null) {
                throw ApplicationException.conflict("Servico " + servicoId + " ja pertence ao compromisso "
                        + servico.compromissoChave);
            }
            servico.compromissoChave = chave;
            alvo.add(servico);
        }
        ordem.compromissos.add(compromisso);

        List<Operacao> operacoes = new ArrayList<>();
        List<Map<String, Object>> reservas = reservarEstoque(alvo, operacoes);
        operacoes.add(Operacao.substituir(pkOs(osId), "ORDEM", json.escrever(ordem), carregada.versao()));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("tipoCompromisso", tipoNormalizado);
        payload.put("chave", chave);
        payload.put("orcamentoId", orcamentoId);
        payload.put("versao", versao);
        payload.put("servicoIds", servicoIds);
        payload.put("reservas", reservas);
        operacoes.add(outbox.fato("execution.commitment.prepared.v1", osId, contexto.sagaId(),
                contexto.correlationId(), contexto.causaId(),
                "execution.commitment.prepared:" + osId + ":" + chave, payload));
        return operacoes;
    }

    public List<Operacao> planejarPreparoCompromissoFase4(Long localOsId, UUID publicOsId, UUID filialId,
                                                          UUID commitmentId, int commitmentRevision,
                                                          UUID reservationId, UUID quoteId, int quoteRevision,
                                                          List<Map<String, Object>> lines, Contexto contexto) {
        if (commitmentRevision < 1 || quoteRevision < 1 || lines.isEmpty()) {
            throw ApplicationException.badRequest("Compromisso F4 exige revisoes e linhas positivas");
        }
        var carregada = carregar(localOsId);
        OrdemExecucao ordem = carregada.valor();
        if (!publicOsId.equals(ordem.osId) || !filialId.equals(ordem.filialId)) {
            throw ApplicationException.conflict("Identidade F4 nao corresponde a OS local do Execution");
        }
        String chave = commitmentId + ":" + commitmentRevision;
        if (ordem.compromissos.stream().anyMatch(c -> commitmentId.toString().equals(c.idCompromisso)
                && Integer.valueOf(commitmentRevision).equals(c.revisaoCompromisso))) {
            log.info("Compromisso F4 {} ja preparado para OS {}", commitmentId, localOsId);
            return List.of();
        }

        List<ServicoExecucao> alvo = new ArrayList<>();
        long pendingWorkCount = ordem.servicos.stream().filter(s -> s.compromissoChave == null).count();
        java.util.Set<String> itensVistos = new java.util.HashSet<>();
        for (Map<String, Object> line : lines) {
            String workItemId = String.valueOf(line.get("idItemTrabalho"));
            String catalogItemId = String.valueOf(line.get("itemCatalogoId"));
            BigDecimal quantity = new BigDecimal(String.valueOf(line.get("quantidade")));
            if (!itensVistos.add(workItemId) || quantity.signum() <= 0) {
                throw ApplicationException.badRequest("Linha de compromisso F4 repetida ou com quantidade invalida");
            }
            ServicoExecucao trabalho = ordem.servicos.stream()
                    .filter(s -> workItemId.equals(s.idItemTrabalho)).findFirst()
                    .orElseThrow(() -> ApplicationException.conflict("Trabalho aprovado nao consta no diagnostico"));
            if (!catalogItemId.equals(trabalho.itemCatalogoId) || trabalho.quantidade == null
                    || trabalho.quantidade.compareTo(quantity) != 0) {
                throw ApplicationException.conflict("Linha aprovada difere do snapshot do diagnostico");
            }
            if (trabalho.compromissoChave != null) {
                throw ApplicationException.conflict("Trabalho ja pertence a outro compromisso");
            }
            trabalho.compromissoChave = chave;
            alvo.add(trabalho);
        }
        if (alvo.size() != pendingWorkCount) {
            throw ApplicationException.conflict("Compromisso F4 deve cobrir todos os trabalhos diagnosticos pendentes");
        }

        Compromisso compromisso = new Compromisso();
        compromisso.chave = chave;
        compromisso.idCompromisso = commitmentId.toString();
        compromisso.revisaoCompromisso = commitmentRevision;
        compromisso.idReserva = reservationId.toString();
        compromisso.idMensagemPreparacao = contexto.causaId();
        compromisso.tipo = TIPO_PRINCIPAL;
        compromisso.sagaId = contexto.sagaId();
        compromisso.orcamentoId = quoteId.toString();
        compromisso.versao = quoteRevision;
        compromisso.servicoIds = alvo.stream().map(s -> s.servicoId).toList();
        ordem.compromissos.add(compromisso);

        List<Operacao> operacoes = new ArrayList<>();
        reservarEstoque(alvo, operacoes);
        operacoes.add(Operacao.substituir(pkOs(localOsId), "ORDEM", json.escrever(ordem), carregada.versao()));

        List<Map<String, Object>> allocations = new ArrayList<>();
        for (ServicoExecucao trabalho : alvo) {
            for (ItemNecessario item : trabalho.itens) {
                allocations.add(Map.of("idItemTrabalho", trabalho.idItemTrabalho,
                        "itemEstoqueId", UUID.nameUUIDFromBytes(("stock-item:" + item.pecaInsumoId)
                                .getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString(),
                        "quantidade", item.quantidade));
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("idReserva", reservationId.toString());
        result.put("idCompromisso", commitmentId.toString());
        result.put("revisaoCompromisso", commitmentRevision);
        result.put("resultado", "PREPARED");
        result.put("codigoMotivo", null);
        result.put("alocacoes", allocations);
        result.put("confirmadoEm", clock.instant().toString());
        operacoes.add(outbox.fatoFase4("execution.commitment.preparation-result.v1", publicOsId, filialId,
                contexto.sagaId(), contexto.correlationId(), contexto.causaId(), "reservation", reservationId,
                1, 1, "commitment-preparation-result:" + reservationId, result));
        return operacoes;
    }

    private List<Map<String, Object>> reservarEstoque(List<ServicoExecucao> servicos, List<Operacao> operacoes) {
        Map<Long, Integer> necessario = new LinkedHashMap<>();
        for (ServicoExecucao servico : servicos) {
            for (ItemNecessario item : servico.itens) {
                if (!item.reservado) necessario.merge(item.pecaInsumoId, item.quantidade, Integer::sum);
            }
        }
        List<Map<String, Object>> reservas = new ArrayList<>();
        for (var entrada : necessario.entrySet()) {
            Documento documento = store.buscar(CatalogoService.PK_PECA, CatalogoService.sk(entrada.getKey()))
                    .orElseThrow(() -> ApplicationException.notFound(
                            "Peca/insumo " + entrada.getKey() + " nao encontrado"));
            PecaInsumo peca = json.ler(documento, PecaInsumo.class);
            peca.reservar(entrada.getValue());
            operacoes.add(Operacao.substituir(CatalogoService.PK_PECA, CatalogoService.sk(peca.id),
                    json.escrever(peca), documento.versao()));
            reservas.add(Map.of("pecaInsumoId", peca.id, "quantidade", entrada.getValue()));
        }
        servicos.forEach(s -> s.itens.forEach(i -> i.reservado = true));
        return reservas;
    }

    private ServicoExecucao adicionarServico(OrdemExecucao ordem, Long servicoId, boolean adicional) {
        Servico catalogado = catalogo.buscarServicoOuNulo(servicoId);
        var servico = new ServicoExecucao();
        servico.servicoId = servicoId;
        servico.adicional = adicional;
        if (catalogado == null) {
            // Ids do Atendimento podem nao existir no catalogo do Execution; mantem o fluxo com valor zero.
            log.warn("Servico {} ausente no catalogo do Execution; usando placeholder", servicoId);
            servico.nome = "Servico " + servicoId;
            servico.valor = BigDecimal.ZERO;
        } else {
            servico.nome = catalogado.nome;
            servico.valor = catalogado.valor;
        }
        ordem.servicos.add(servico);
        return servico;
    }

    // ---------- operacoes do mecanico (REST) ----------

    public OrdemExecucao atribuirMecanico(Long osId, String mecanicoId, String mecanicoEmail) {
        var carregada = carregar(osId);
        carregada.valor().mecanicoId = mecanicoId;
        carregada.valor().mecanicoEmail = mecanicoEmail;
        salvar(osId, carregada, List.of());
        return carregada.valor();
    }

    public OrdemExecucao registrarLaudo(Long osId, String laudo, Ator ator) {
        var carregada = carregar(osId);
        OrdemExecucao ordem = carregada.valor();
        exigirMecanico(ordem, ator);
        if (ordem.statusDiagnostico == StatusDiagnostico.FINALIZADO) {
            throw ApplicationException.conflict("Diagnostico ja finalizado");
        }
        ordem.laudo = laudo;
        salvar(osId, carregada, List.of());
        return ordem;
    }

    public OrdemExecucao definirItensNecessarios(Long osId, Long servicoId, List<ItemRequisitado> itens, Ator ator) {
        var carregada = carregar(osId);
        OrdemExecucao ordem = carregada.valor();
        exigirMecanico(ordem, ator);
        ServicoExecucao servico = ordem.servico(servicoId);
        if (servico.compromissoChave != null) {
            throw ApplicationException.conflict("Servico ja comprometido; itens nao podem mais ser alterados");
        }
        servico.itens = montarItens(itens);
        salvar(osId, carregada, List.of());
        return ordem;
    }

    public OrdemExecucao finalizarDiagnostico(Long osId, Ator ator) {
        var carregada = carregar(osId);
        OrdemExecucao ordem = carregada.valor();
        exigirMecanico(ordem, ator);
        if (ordem.statusDiagnostico == StatusDiagnostico.FINALIZADO) {
            throw ApplicationException.conflict("Diagnostico ja finalizado");
        }
        if (ordem.laudo == null || ordem.laudo.isBlank()) {
            throw ApplicationException.badRequest("Laudo e obrigatorio para finalizar o diagnostico");
        }
        ordem.statusDiagnostico = StatusDiagnostico.FINALIZADO;
        ordem.diagnosticoFinalizadoEm = clock.instant();

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("diagnosticoId", ordem.diagnosticoId);
        payload.put("laudo", ordem.laudo);
        payload.put("trabalhoProposto", ordem.servicos.stream().filter(s -> !s.adicional)
                .map(this::propostaDe).toList());
        salvar(osId, carregada, List.of(outbox.fato("execution.diagnosis.completed.v1", osId, ordem.sagaId,
                ordem.correlationId, null, "execution.diagnosis.completed:" + osId, payload)));
        return ordem;
    }

    public OrdemExecucao iniciarServico(Long osId, Long servicoId, Ator ator) {
        var carregada = carregar(osId);
        OrdemExecucao ordem = carregada.valor();
        exigirMecanico(ordem, ator);
        ServicoExecucao servico = ordem.servico(servicoId);
        Compromisso compromisso = servico.compromissoChave == null ? null
                : ordem.compromisso(servico.compromissoChave);
        if (compromisso == null || compromisso.status == StatusCompromisso.CONCLUIDO) {
            throw ApplicationException.conflict("Servico sem compromisso preparado (orcamento aprovado)");
        }
        if (servico.status != StatusServico.PENDENTE) throw ApplicationException.conflict("Servico ja iniciado");

        List<Operacao> operacoes = new ArrayList<>();
        for (ItemNecessario item : servico.itens) {
            if (!item.reservado || item.consumido) continue;
            Documento documento = store.buscar(CatalogoService.PK_PECA, CatalogoService.sk(item.pecaInsumoId))
                    .orElseThrow(() -> ApplicationException.notFound("Peca/insumo " + item.pecaInsumoId));
            PecaInsumo peca = json.ler(documento, PecaInsumo.class);
            peca.consumir(item.quantidade);
            item.consumido = true;
            operacoes.add(Operacao.substituir(CatalogoService.PK_PECA, CatalogoService.sk(peca.id),
                    json.escrever(peca), documento.versao()));
        }
        Instant agora = clock.instant();
        servico.status = StatusServico.EM_EXECUCAO;
        servico.iniciadoEm = agora;
        compromisso.status = StatusCompromisso.EM_EXECUCAO;
        if (!compromisso.trabalhoIniciadoPublicado) {
            compromisso.trabalhoIniciadoPublicado = true;
            if (ordem.osId != null && ordem.filialId != null && compromisso.idCompromisso != null) {
                Map<String, Object> dados = new LinkedHashMap<>();
                dados.put("idInicio", UUID.nameUUIDFromBytes(("work-start:" + compromisso.idCompromisso + ":"
                        + compromisso.revisaoCompromisso).getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString());
                dados.put("idItemTrabalho", servico.idItemTrabalho);
                dados.put("idCompromisso", compromisso.idCompromisso);
                dados.put("revisaoCompromisso", compromisso.revisaoCompromisso);
                dados.put("iniciadoEm", agora.toString());
                dados.put("primeiroInicioFisico", true);
                operacoes.add(outbox.fatoFase4("execution.work.started.v1", ordem.osId, ordem.filialId,
                        compromisso.sagaId, ordem.correlationId, compromisso.idMensagemPreparacao, "commitment",
                        UUID.fromString(compromisso.idCompromisso), compromisso.revisaoCompromisso + 1L, 2,
                        "work-started:" + compromisso.idCompromisso + ":" + compromisso.revisaoCompromisso,
                        dados));
            } else {
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("tipoCompromisso", compromisso.tipo);
                payload.put("chave", compromisso.chave);
                payload.put("servicoId", servicoId);
                payload.put("iniciadoEm", agora.toString());
                operacoes.add(outbox.fato("execution.work.started.v1", osId, compromisso.sagaId, ordem.correlationId,
                        null, "execution.work.started:" + osId + ":" + compromisso.chave, payload));
            }
        }
        salvar(osId, carregada, operacoes);
        return ordem;
    }

    public OrdemExecucao finalizarServico(Long osId, Long servicoId, Ator ator) {
        var carregada = carregar(osId);
        OrdemExecucao ordem = carregada.valor();
        exigirMecanico(ordem, ator);
        ServicoExecucao servico = ordem.servico(servicoId);
        if (servico.status != StatusServico.EM_EXECUCAO) {
            throw ApplicationException.conflict("Servico nao esta em execucao");
        }
        Instant agora = clock.instant();
        servico.status = StatusServico.FINALIZADO;
        servico.finalizadoEm = agora;

        List<Operacao> operacoes = new ArrayList<>();
        operacoes.add(atualizarMetrica(servico));

        Compromisso compromisso = ordem.compromisso(servico.compromissoChave);
        boolean concluido = ordem.servicos.stream().filter(s -> compromisso.chave.equals(s.compromissoChave))
                .allMatch(s -> s.status == StatusServico.FINALIZADO);
        if (concluido) {
            compromisso.status = StatusCompromisso.CONCLUIDO;
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("tipoCompromisso", compromisso.tipo);
            payload.put("chave", compromisso.chave);
            payload.put("evidencias", ordem.servicos.stream()
                    .filter(s -> compromisso.chave.equals(s.compromissoChave)).map(this::evidenciaDe).toList());
            operacoes.add(outbox.fato("execution.commitment.completed.v1", osId, compromisso.sagaId,
                    ordem.correlationId, null, "execution.commitment.completed:" + osId + ":" + compromisso.chave,
                    payload));
        }
        salvar(osId, carregada, operacoes);
        return ordem;
    }

    public OrdemExecucao proporReparoAdicional(Long osId, List<ServicoAdicionalRequisitado> servicos,
                                              String chaveRequisicao, Ator ator) {
        var carregada = carregar(osId);
        OrdemExecucao ordem = carregada.valor();
        exigirMecanico(ordem, ator);
        String requestId = chaveRequisicao == null || chaveRequisicao.isBlank()
                ? UUID.randomUUID().toString() : chaveRequisicao;
        if (ordem.propostasAdicionais.contains(requestId)) return ordem;
        if (!ordem.algumServicoIniciado()) {
            throw ApplicationException.conflict("Reparo adicional exige que a execucao ja tenha sido iniciada");
        }
        List<ServicoExecucao> novos = new ArrayList<>();
        for (ServicoAdicionalRequisitado requisitado : servicos) {
            if (ordem.servicos.stream().anyMatch(s -> s.servicoId.equals(requisitado.servicoId()))) {
                throw ApplicationException.conflict("Servico " + requisitado.servicoId() + " ja existe na ordem");
            }
            Servico catalogado = catalogo.buscarServico(requisitado.servicoId());
            var servico = new ServicoExecucao();
            servico.servicoId = catalogado.id;
            servico.nome = catalogado.nome;
            servico.valor = catalogado.valor;
            servico.adicional = true;
            servico.itens = montarItens(requisitado.itens());
            novos.add(servico);
        }
        ordem.servicos.addAll(novos);
        ordem.propostasAdicionais.add(requestId);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("additionalRequestId", requestId);
        payload.put("trabalhoProposto", novos.stream().map(this::propostaDe).toList());
        salvar(osId, carregada, List.of(outbox.fato("execution.additional-work.proposed.v1", osId, null,
                ordem.correlationId, null, "execution.additional-work.proposed:" + osId + ":" + requestId,
                payload)));
        return ordem;
    }

    // ---------- apoio ----------

    private List<ItemNecessario> montarItens(List<ItemRequisitado> requisitados) {
        List<ItemNecessario> itens = new ArrayList<>();
        if (requisitados.stream().map(ItemRequisitado::pecaInsumoId).distinct().count() != requisitados.size()) {
            throw ApplicationException.badRequest("Peca/insumo repetido na lista de itens necessarios");
        }
        for (ItemRequisitado requisitado : requisitados) {
            if (requisitado.quantidade() <= 0) throw ApplicationException.badRequest("Quantidade deve ser > 0");
            PecaInsumo peca = catalogo.buscarPeca(requisitado.pecaInsumoId());
            var item = new ItemNecessario();
            item.pecaInsumoId = peca.id;
            item.nome = peca.nome;
            item.quantidade = requisitado.quantidade();
            itens.add(item);
        }
        return itens;
    }

    private Map<String, Object> propostaDe(ServicoExecucao servico) {
        Map<String, Object> proposta = new LinkedHashMap<>();
        proposta.put("servicoId", servico.servicoId);
        proposta.put("descricaoCongelada", servico.nome);
        proposta.put("quantidade", 1);
        proposta.put("valorUnitarioReferencia", servico.valor);
        proposta.put("itensNecessarios", servico.itens.stream().map(i -> Map.of(
                "pecaInsumoId", i.pecaInsumoId, "nome", i.nome, "quantidade", i.quantidade)).toList());
        return proposta;
    }

    private Map<String, Object> evidenciaDe(ServicoExecucao servico) {
        Map<String, Object> evidencia = new LinkedHashMap<>();
        evidencia.put("servicoId", servico.servicoId);
        evidencia.put("nome", servico.nome);
        evidencia.put("iniciadoEm", String.valueOf(servico.iniciadoEm));
        evidencia.put("finalizadoEm", String.valueOf(servico.finalizadoEm));
        evidencia.put("duracaoSegundos", duracaoSegundos(servico));
        evidencia.put("itensConsumidos", servico.itens.stream().filter(i -> i.consumido).map(i -> Map.of(
                "pecaInsumoId", i.pecaInsumoId, "nome", i.nome, "quantidade", i.quantidade)).toList());
        return evidencia;
    }

    private static long duracaoSegundos(ServicoExecucao servico) {
        return Math.max(0, Duration.between(servico.iniciadoEm, servico.finalizadoEm).getSeconds());
    }

    private Operacao atualizarMetrica(ServicoExecucao servico) {
        String sk = CatalogoService.sk(servico.servicoId);
        var existente = store.buscar(CatalogoService.PK_METRICA, sk);
        MetricaServico metrica = existente.map(d -> json.ler(d, MetricaServico.class)).orElseGet(() -> {
            var nova = new MetricaServico();
            nova.servicoId = servico.servicoId;
            return nova;
        });
        metrica.nomeServico = servico.nome;
        metrica.quantidadeExecucoes++;
        metrica.somaSegundos += duracaoSegundos(servico);
        return existente.isPresent()
                ? Operacao.substituir(CatalogoService.PK_METRICA, sk, json.escrever(metrica),
                existente.get().versao())
                : Operacao.criar(CatalogoService.PK_METRICA, sk, json.escrever(metrica));
    }

    private void salvar(Long osId, Versionado<OrdemExecucao> carregada, List<Operacao> extras) {
        List<Operacao> operacoes = new ArrayList<>();
        operacoes.add(Operacao.substituir(pkOs(osId), "ORDEM", json.escrever(carregada.valor()),
                carregada.versao()));
        operacoes.addAll(extras);
        store.gravar(operacoes);
    }

    private static void exigirMecanico(OrdemExecucao ordem, Ator ator) {
        if (ator != null && "MECANICO".equals(ator.papel()) && ordem.mecanicoId != null
                && !ordem.mecanicoId.equals(ator.id())) {
            throw ApplicationException.forbidden("Ordem atribuida a outro mecanico");
        }
    }
}
