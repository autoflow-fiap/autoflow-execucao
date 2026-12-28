package com.autoflowexecucao.application.service;

import com.autoflowexecucao.application.exception.ApplicationException;
import com.autoflowexecucao.application.service.ExecucaoService.Contexto;
import com.autoflowexecucao.infrastructure.persistence.DocumentoJson;
import com.autoflowexecucao.infrastructure.persistence.DocumentoStore;
import com.autoflowexecucao.infrastructure.persistence.DocumentoStore.Operacao;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Inbox idempotente dos comandos de execution-commands: efeito e registro de inbox na mesma transacao. */
@Service
public class ExecucaoComandoService {
    public static final String PK_INBOX = "INBOX";
    static final String DIAGNOSIS_START = "execution.diagnosis.start.v1";
    static final String COMMITMENT_PREPARE = "execution.commitment.prepare.v1";

    public static class MensagemInvalidaException extends RuntimeException {
        public MensagemInvalidaException(String message) {
            super(message);
        }
    }

    private final DocumentoStore store;
    private final DocumentoJson json;
    private final ExecucaoService execucao;
    private final Clock clock;

    public ExecucaoComandoService(DocumentoStore store, DocumentoJson json, ExecucaoService execucao, Clock clock) {
        this.store = store;
        this.json = json;
        this.execucao = execucao;
        this.clock = clock;
    }

    /** @return true quando a mensagem foi processada (ou ja havia sido) e pode ser removida da fila. */
    public boolean processar(String corpo) {
        JsonNode envelope;
        try {
            envelope = json.mapper().readTree(corpo);
        } catch (JsonProcessingException exception) {
            throw new MensagemInvalidaException("Mensagem nao e um JSON valido");
        }
        String tipo = texto(envelope, "tipoMensagem");
        UUID mensagemId = uuid(texto(envelope, "mensagemId"), "mensagemId");
        String chaveIdempotencia = envelope.path("chaveIdempotencia").asText(mensagemId.toString());
        Long osId = osId(texto(envelope, "ordemServicoId"));

        if (store.buscar(PK_INBOX, mensagemId.toString()).isPresent()
                || store.buscar(PK_INBOX, "idem:" + chaveIdempotencia).isPresent()) {
            return true;
        }
        var contexto = new Contexto(opcional(envelope, "sagaId"), opcional(envelope, "correlationId"),
                mensagemId.toString());
        JsonNode payload = envelope.path("payload");

        List<Operacao> efeito = switch (tipo) {
            case DIAGNOSIS_START -> execucao.planejarInicioDiagnostico(osId, texto(payload, "diagnosticoId"),
                    ids(payload.path("servicoIds")), contexto);
            case COMMITMENT_PREPARE -> execucao.planejarPreparoCompromisso(osId,
                    payload.path("tipoCompromisso").asText("PRINCIPAL"), texto(payload, "chave"),
                    opcional(payload, "orcamentoId"),
                    payload.hasNonNull("versao") ? payload.get("versao").asInt() : null,
                    ids(payload.path("servicoIds")), contexto);
            default -> throw new MensagemInvalidaException("Tipo de comando desconhecido: " + tipo);
        };

        List<Operacao> operacoes = new ArrayList<>(efeito);
        String registro = json.escrever(java.util.Map.of("tipo", tipo, "processadoEm", clock.instant().toString()));
        operacoes.add(Operacao.criar(PK_INBOX, mensagemId.toString(), registro));
        operacoes.add(Operacao.criar(PK_INBOX, "idem:" + chaveIdempotencia, registro));
        store.gravar(operacoes);
        return true;
    }

    private static String texto(JsonNode no, String campo) {
        String valor = no.path(campo).asText("");
        if (valor.isBlank()) throw new MensagemInvalidaException("Campo obrigatorio ausente: " + campo);
        return valor;
    }

    private static String opcional(JsonNode no, String campo) {
        String valor = no.path(campo).asText("");
        return valor.isBlank() ? null : valor;
    }

    private static UUID uuid(String valor, String campo) {
        try {
            return UUID.fromString(valor);
        } catch (IllegalArgumentException exception) {
            throw new MensagemInvalidaException("UUID invalido em " + campo);
        }
    }

    private static Long osId(String valor) {
        try {
            return Long.valueOf(valor);
        } catch (NumberFormatException exception) {
            throw new MensagemInvalidaException("ordemServicoId invalido");
        }
    }

    private static List<Long> ids(JsonNode no) {
        List<Long> ids = new ArrayList<>();
        if (no != null && no.isArray()) no.forEach(item -> ids.add(item.asLong()));
        if (ids.isEmpty() && !(no != null && no.isArray())) {
            throw ApplicationException.badRequest("servicoIds ausente");
        }
        return ids;
    }
}
