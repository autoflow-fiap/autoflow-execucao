package com.autoflowexecucao.infrastructure.messaging;

import com.autoflowexecucao.application.service.FatoOutbox;
import com.autoflowexecucao.infrastructure.persistence.ConflitoDeVersaoException;
import com.autoflowexecucao.infrastructure.persistence.DocumentoJson;
import com.autoflowexecucao.infrastructure.persistence.DocumentoStore;
import com.autoflowexecucao.infrastructure.persistence.DocumentoStore.Documento;
import com.autoflowexecucao.infrastructure.persistence.DocumentoStore.Operacao;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/** Publica os fatos da outbox em atendimento-events; so marca como enviado apos a confirmacao do SQS. */
@Component
public class ExecucaoOutboxPublisher {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(ExecucaoOutboxPublisher.class);
    static final int MAX_TENTATIVAS = 10;

    private final DocumentoStore store;
    private final DocumentoJson json;
    private final SqsClient sqsClient;
    private final Clock clock;
    private final boolean enabled;
    private final String queueUrl;

    public ExecucaoOutboxPublisher(DocumentoStore store, DocumentoJson json, SqsClient sqsClient, Clock clock,
                                   @Value("${app.sqs.publisher.enabled:false}") boolean enabled,
                                   @Value("${app.sqs.atendimento-events-url:}") String queueUrl) {
        this.store = store;
        this.json = json;
        this.sqsClient = sqsClient;
        this.clock = clock;
        this.enabled = enabled;
        this.queueUrl = queueUrl;
    }

    @Scheduled(fixedDelayString = "${app.sqs.poll-delay-ms:1000}")
    public void publicar() {
        if (!enabled) return;
        Instant agora = clock.instant();
        List<Documento> pendentes = store.pendentes(agora.toString(), 50);
        for (Documento documento : pendentes) {
            var mensagem = json.ler(documento, FatoOutbox.Mensagem.class);
            try {
                if (queueUrl.isBlank()) throw new IllegalStateException("URL SQS nao configurada");
                sqsClient.sendMessage(SendMessageRequest.builder().queueUrl(queueUrl)
                        .messageBody(mensagem.corpo).build());
                mensagem.ultimoErro = null;
                gravar(documento, mensagem, null);
            } catch (RuntimeException exception) {
                mensagem.tentativas++;
                mensagem.ultimoErro = exception.getClass().getSimpleName();
                if (mensagem.tentativas >= MAX_TENTATIVAS) {
                    mensagem.quarentena = true;
                    log.error("Fato {} em quarentena apos {} tentativas", mensagem.mensagemId, mensagem.tentativas);
                    gravar(documento, mensagem, null);
                } else {
                    long espera = Math.min(900, 5L * (1L << Math.min(mensagem.tentativas - 1, 7)));
                    gravar(documento, mensagem, agora.plusSeconds(espera).toString());
                }
            }
        }
    }

    private void gravar(Documento documento, FatoOutbox.Mensagem mensagem, String proximoEnvio) {
        try {
            store.gravar(List.of(Operacao.substituirPendente(documento.pk(), documento.sk(),
                    json.escrever(mensagem), documento.versao(), proximoEnvio)));
        } catch (ConflitoDeVersaoException exception) {
            log.warn("Outbox {} alterada concorrentemente; sera reavaliada", documento.sk());
        }
    }
}
