package com.autoflowexecucao.application.service;

import com.autoflowexecucao.infrastructure.persistence.DocumentoJson;
import com.autoflowexecucao.infrastructure.persistence.DocumentoStore.Operacao;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import java.util.Map;

/** Monta fatos no envelope esperado por atendimento-events e os grava na outbox, junto da transacao do efeito. */
@Service
public class FatoOutbox {
    public static final String PK = "OUTBOX";
    public static final String ORIGEM = "execution";

    private final DocumentoJson json;
    private final Clock clock;

    public FatoOutbox(DocumentoJson json, Clock clock) {
        this.json = json;
        this.clock = clock;
    }

    public static class Mensagem {
        public String mensagemId;
        public String corpo;
        public int tentativas;
        public String ultimoErro;
        public boolean quarentena;
    }

    /** O mensagemId e derivado da chave de idempotencia: reenvios do mesmo fato nunca mudam de conteudo. */
    public Operacao fato(String tipo, Long ordemServicoId, String sagaId, String correlationId, String causaId,
                         String chaveIdempotencia, Object payload) {
        UUID mensagemId = UUID.nameUUIDFromBytes(chaveIdempotencia.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        Instant agora = clock.instant();
        ObjectNode envelope = json.mapper().createObjectNode();
        envelope.put("naturezaMensagem", "fact");
        envelope.put("tipoMensagem", tipo);
        envelope.put("versaoEsquema", 1);
        envelope.put("mensagemId", mensagemId.toString());
        envelope.put("servicoOrigem", ORIGEM);
        envelope.put("ordemServicoId", String.valueOf(ordemServicoId));
        if (correlationId != null) envelope.put("correlationId", correlationId);
        if (causaId != null) envelope.put("idCausadora", causaId);
        if (sagaId != null) envelope.put("sagaId", sagaId);
        envelope.put("chaveIdempotencia", chaveIdempotencia);
        envelope.put("tipoAgregado", "serviceOrder");
        envelope.put("idAgregado", String.valueOf(ordemServicoId));
        envelope.put("ocorridoEm", agora.toString());
        envelope.set("payload", json.mapper().valueToTree(payload));

        var mensagem = new Mensagem();
        mensagem.mensagemId = mensagemId.toString();
        mensagem.corpo = envelope.toString();
        return Operacao.criarPendente(PK, mensagemId.toString(), json.escrever(mensagem), agora.toString());
    }

    /** Envelope F4 canônico para eventos cuja persistência local foi concluída na mesma transação documental. */
    public Operacao fatoFase4(String tipo, UUID osId, UUID filialId, String sagaId, String correlationId,
                              String causaId, String tipoAgregado, UUID idAgregado, long versaoAgregado,
                              long sequenciaPublicacao, String chaveIdempotencia, Map<String, Object> dados) {
        UUID mensagemId = UUID.nameUUIDFromBytes(chaveIdempotencia.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        Instant agora = clock.instant();
        ObjectNode envelope = json.mapper().createObjectNode();
        envelope.put("naturezaMensagem", "event");
        envelope.put("tipoMensagem", tipo);
        envelope.put("versaoEsquema", 1);
        envelope.put("idMensagem", mensagemId.toString());
        envelope.put("servicoOrigem", ORIGEM);
        envelope.put("ordemServicoId", osId.toString());
        envelope.put("filialId", filialId.toString());
        envelope.put("correlationId", correlationId);
        envelope.put("idCausadora", causaId);
        envelope.put("idSaga", sagaId);
        if (dados.containsKey("idCompromisso")) {
            envelope.put("idCompromisso", dados.get("idCompromisso").toString());
            envelope.put("revisaoCompromisso", ((Number) dados.get("revisaoCompromisso")).longValue());
        }
        envelope.put("chaveIdempotencia", chaveIdempotencia);
        envelope.put("tipoAgregado", tipoAgregado);
        envelope.put("idAgregado", idAgregado.toString());
        envelope.put("versaoAgregado", versaoAgregado);
        envelope.put("sequenciaPublicacao", sequenciaPublicacao);
        envelope.put("ocorridoEm", agora.toString());
        envelope.set("dados", json.mapper().valueToTree(dados));

        var mensagem = new Mensagem();
        mensagem.mensagemId = mensagemId.toString();
        mensagem.corpo = envelope.toString();
        return Operacao.criarPendente(PK, mensagemId.toString(), json.escrever(mensagem), agora.toString());
    }
}
