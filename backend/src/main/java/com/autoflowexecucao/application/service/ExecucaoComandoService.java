package com.autoflowexecucao.application.service;

import com.autoflowexecucao.application.exception.ApplicationException;
import com.autoflowexecucao.application.service.ExecucaoService.Contexto;
import com.autoflowexecucao.infrastructure.persistence.DocumentoJson;
import com.autoflowexecucao.infrastructure.persistence.DocumentoStore;
import com.autoflowexecucao.infrastructure.persistence.DocumentoStore.Documento;
import com.autoflowexecucao.infrastructure.persistence.DocumentoStore.Operacao;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Inbox idempotente: identidade local, agregado e evento de saída compartilham uma transação documental. */
@Service
public class ExecucaoComandoService {
    public static final String PK_INBOX = "INBOX";
    public static final String PK_INTEGRATION_ORDER = "INTEGRATION_ORDER";
    static final String DIAGNOSIS_START = "execution.diagnosis.start.v1";
    static final String COMMITMENT_PREPARE = "execution.commitment.prepare.v1";

    public static class MensagemInvalidaException extends RuntimeException {
        public MensagemInvalidaException(String message) { super(message); }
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

    /** @return true quando a mensagem foi processada (ou já havia sido) e pode ser removida da fila. */
    public boolean processar(String corpo) {
        JsonNode envelope;
        try {
            envelope = json.mapper().readTree(corpo);
        } catch (JsonProcessingException exception) {
            throw new MensagemInvalidaException("Mensagem não é um JSON válido");
        }
        String tipo = obrigatorio(envelope, "tipoMensagem");
        UUID mensagemId = uuid(valor(envelope, "idMensagem", "mensagemId"), "idMensagem");
        String chaveIdempotencia = envelope.path("chaveIdempotencia").asText(mensagemId.toString());
        JsonNode dados = envelope.has("dados") ? envelope.path("dados") : envelope.path("payload");
        String rawOsId = obrigatorio(envelope, "ordemServicoId");
        String rawBranchId = envelope.path("filialId").asText("");
        boolean contratoComIdentidade = envelope.has("idMensagem");
        if (contratoComIdentidade) validarEnvelopeComIdentidade(envelope, tipo);
        String agregado = contratoComIdentidade ? envelope.path("idAgregado").asText("") + "|"
                + envelope.path("versaoAgregado").asText("") + "|"
                + envelope.path("idCompromisso").asText("") + "|"
                + envelope.path("revisaoCompromisso").asText("") : "";
        String fingerprint = sha256(tipo + "|" + rawOsId + "|" + rawBranchId + "|" + agregado + "|" + dados);
        String bodyHash = sha256(corpo);

        var porMensagem = store.buscar(PK_INBOX, mensagemId.toString());
        if (porMensagem.isPresent()) {
            JsonNode salvo = lerJson(porMensagem.get().json());
            if (!bodyHash.equals(salvo.path("bodyHash").asText())) {
                throw new MensagemInvalidaException("Mensagem " + mensagemId + " reenviada com conteúdo diferente");
            }
            return true;
        }
        var porChave = store.buscar(PK_INBOX, "idem:" + chaveIdempotencia);
        if (porChave.isPresent()) {
            JsonNode salvo = lerJson(porChave.get().json());
            if (!fingerprint.equals(salvo.path("fingerprint").asText())) {
                throw new MensagemInvalidaException("Chave de idempotência reutilizada com dados diferentes");
            }
            return true;
        }

        String contextoSaga = valor(envelope, "idSaga", "sagaId");
        String correlation = envelope.path("correlationId").asText("");
        if (contratoComIdentidade && correlation.isBlank()) {
            throw new MensagemInvalidaException("Campo obrigatório ausente: correlationId");
        }
        if (correlation.isBlank()) correlation = null;
        Contexto contexto = new Contexto(contextoSaga, correlation, mensagemId.toString());
        List<Operacao> operacoes;
        if (contratoComIdentidade) {
            UUID publicOsId = uuid(rawOsId, "ordemServicoId");
            UUID filialId = uuid(rawBranchId, "filialId");
            String diagnosticoId = DIAGNOSIS_START.equals(tipo)
                    ? uuid(obrigatorio(dados, "diagnosticoId"), "diagnosticoId").toString() : null;
            var identityDocument = store.buscar(PK_INTEGRATION_ORDER, publicOsId.toString());
            long localOsId;
            List<Operacao> identityOperation = List.of();
            if (identityDocument.isPresent()) {
                JsonNode identity = lerJson(identityDocument.get().json());
                localOsId = identity.path("localOsId").asLong(0);
                if (!filialId.toString().equals(identity.path("filialId").asText())) {
                    throw new MensagemInvalidaException("filialId não corresponde à identidade local da OS");
                }
                if (localOsId <= 0 || (diagnosticoId != null
                        && !diagnosticoId.equals(identity.path("diagnosticoId").asText()))) {
                    throw new MensagemInvalidaException("Identidade local de OS/diagnóstico inválida");
                }
            } else {
                if (diagnosticoId == null) {
                    throw new MensagemInvalidaException("Compromisso recebido antes da identidade de diagnostico");
                }
                localOsId = store.proximoId("fase4-order");
                Map<String, Object> identity = new LinkedHashMap<>();
                identity.put("localOsId", localOsId);
                identity.put("filialId", filialId.toString());
                identity.put("diagnosticoId", diagnosticoId);
                identity.put("sagaId", contextoSaga);
                identity.put("correlationId", correlation);
                identity.put("causaId", mensagemId.toString());
                identityOperation = List.of(Operacao.criar(PK_INTEGRATION_ORDER, publicOsId.toString(),
                        json.escrever(identity)));
            }
            if (DIAGNOSIS_START.equals(tipo)) {
                operacoes = new ArrayList<>(execucao.planejarInicioDiagnostico(localOsId, diagnosticoId,
                        contexto, publicOsId, filialId));
            } else {
                UUID commitmentId = uuid(obrigatorio(envelope, "idCompromisso"), "idCompromisso");
                operacoes = new ArrayList<>(execucao.planejarPreparoCompromisso(localOsId, publicOsId,
                        filialId, commitmentId, envelope.path("revisaoCompromisso").asInt(0),
                        uuid(obrigatorio(dados, "idReserva"), "idReserva"),
                        uuid(obrigatorio(dados, "idOrcamento"), "idOrcamento"),
                        dados.path("revisaoOrcamento").asInt(0), linhas(dados.path("linhas")), contexto));
            }
            operacoes.addAll(0, identityOperation);
        } else {
            long localOsId = osIdNumerico(rawOsId);
            operacoes = new ArrayList<>(switch (tipo) {
                case DIAGNOSIS_START -> execucao.planejarInicioDiagnostico(localOsId,
                        obrigatorio(dados, "diagnosticoId"), ids(dados.path("servicoIds")), contexto);
                case COMMITMENT_PREPARE -> execucao.planejarPreparoCompromisso(localOsId,
                        dados.path("tipoCompromisso").asText("PRINCIPAL"), obrigatorio(dados, "chave"),
                        textoOpcional(dados, "orcamentoId"),
                        dados.hasNonNull("versao") ? dados.get("versao").asInt() : null,
                        ids(dados.path("servicoIds")), contexto);
                default -> throw new MensagemInvalidaException("Tipo de comando desconhecido: " + tipo);
            });
        }

        Map<String, Object> registro = new LinkedHashMap<>();
        registro.put("tipo", tipo);
        registro.put("bodyHash", bodyHash);
        registro.put("fingerprint", fingerprint);
        registro.put("processadoEm", clock.instant().toString());
        registro.put("chaveIdempotencia", chaveIdempotencia);
        String jsonRegistro = json.escrever(registro);
        operacoes.add(Operacao.criar(PK_INBOX, mensagemId.toString(), jsonRegistro));
        operacoes.add(Operacao.criar(PK_INBOX, "idem:" + chaveIdempotencia, jsonRegistro));
        store.gravar(operacoes);
        return true;
    }

    private JsonNode lerJson(String source) {
        try {
            return json.mapper().readTree(source);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Registro local de Inbox/identidade inválido", exception);
        }
    }

    private static void validarEnvelopeComIdentidade(JsonNode envelope, String tipo) {
        if (!DIAGNOSIS_START.equals(tipo) && !COMMITMENT_PREPARE.equals(tipo)) {
            throw new MensagemInvalidaException("Comando F4 não suportado: " + tipo);
        }
        if (!"command".equals(obrigatorio(envelope, "naturezaMensagem"))
                || envelope.path("versaoEsquema").asInt(0) != 1
                || !"atendimento".equals(obrigatorio(envelope, "servicoOrigem"))
                || !(DIAGNOSIS_START.equals(tipo) ? "serviceOrder" : "commitment")
                .equals(obrigatorio(envelope, "tipoAgregado"))) {
            throw new MensagemInvalidaException("Envelope F4 incompatível com execution.diagnosis.start.v1");
        }
        uuid(obrigatorio(envelope, "idMensagem"), "idMensagem");
        uuid(obrigatorio(envelope, "ordemServicoId"), "ordemServicoId");
        uuid(obrigatorio(envelope, "filialId"), "filialId");
        uuid(obrigatorio(envelope, "correlationId"), "correlationId");
        uuid(obrigatorio(envelope, "idCausadora"), "idCausadora");
        uuid(obrigatorio(envelope, "idSaga"), "idSaga");
        uuid(obrigatorio(envelope, "idAgregado"), "idAgregado");
        if (COMMITMENT_PREPARE.equals(tipo)) {
            String commitmentId = uuid(obrigatorio(envelope, "idCompromisso"), "idCompromisso").toString();
            if (!commitmentId.equals(envelope.path("idAgregado").asText())
                    || envelope.path("revisaoCompromisso").asInt(0) < 1) {
                throw new MensagemInvalidaException("Identidade/revisao do compromisso F4 invalida");
            }
        }
        if (envelope.path("versaoAgregado").asLong(0) < 1
                || envelope.path("sequenciaPublicacao").asLong(0) < 1) {
            throw new MensagemInvalidaException("Versão e sequência do agregado F4 devem ser positivas");
        }
        String key = obrigatorio(envelope, "chaveIdempotencia");
        if (key.length() < 16 || key.length() > 128) {
            throw new MensagemInvalidaException("chaveIdempotencia fora do tamanho do contrato F4");
        }
        try {
            java.time.Instant.parse(obrigatorio(envelope, "ocorridoEm"));
        } catch (java.time.format.DateTimeParseException exception) {
            throw new MensagemInvalidaException("ocorridoEm inválido no envelope F4");
        }
    }

    private static String obrigatorio(JsonNode no, String campo) {
        String value = no.path(campo).asText("");
        if (value.isBlank()) throw new MensagemInvalidaException("Campo obrigatório ausente: " + campo);
        return value;
    }

    private static String valor(JsonNode no, String atual, String legado) {
        String value = no.path(atual).asText("");
        return value.isBlank() ? no.path(legado).asText("") : value;
    }

    private static String textoOpcional(JsonNode no, String campo) {
        String value = no.path(campo).asText("");
        return value.isBlank() ? null : value;
    }

    private List<Map<String, Object>> linhas(JsonNode node) {
        if (!node.isArray() || node.isEmpty()) {
            throw new MensagemInvalidaException("Linhas do compromisso F4 ausentes");
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (JsonNode line : node) {
            result.add(json.mapper().convertValue(line, new TypeReference<>() { }));
        }
        return result;
    }

    private static UUID uuid(String value, String field) {
        try { return UUID.fromString(value); }
        catch (IllegalArgumentException exception) { throw new MensagemInvalidaException("UUID inválido em " + field); }
    }

    private static long osIdNumerico(String value) {
        try { return Long.parseLong(value); }
        catch (NumberFormatException exception) { throw new MensagemInvalidaException("ordemServicoId inválido"); }
    }

    private static List<Long> ids(JsonNode node) {
        List<Long> ids = new ArrayList<>();
        if (node != null && node.isArray()) node.forEach(item -> ids.add(item.asLong()));
        if (ids.isEmpty() && (node == null || !node.isArray())) {
            throw ApplicationException.badRequest("servicoIds ausente");
        }
        return ids;
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 indisponível", exception);
        }
    }
}
