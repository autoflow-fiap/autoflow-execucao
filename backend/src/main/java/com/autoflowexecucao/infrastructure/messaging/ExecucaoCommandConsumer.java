package com.autoflowexecucao.infrastructure.messaging;

import com.autoflowexecucao.application.service.ExecucaoComandoService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.DeleteMessageRequest;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageRequest;

/** Consome execution-commands. A mensagem so e removida apos sucesso; falhas seguem retry e DLQ da fila. */
@Component
public class ExecucaoCommandConsumer {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(ExecucaoCommandConsumer.class);

    private final SqsClient sqsClient;
    private final ExecucaoComandoService comandos;
    private final boolean enabled;
    private final String queueUrl;

    public ExecucaoCommandConsumer(SqsClient sqsClient, ExecucaoComandoService comandos,
                                   @Value("${app.sqs.consumer.enabled:false}") boolean enabled,
                                   @Value("${app.sqs.execution-commands-url:}") String queueUrl) {
        this.sqsClient = sqsClient;
        this.comandos = comandos;
        this.enabled = enabled;
        this.queueUrl = queueUrl;
    }

    @Scheduled(fixedDelayString = "${app.sqs.poll-delay-ms:1000}")
    public void consumir() {
        if (!enabled || queueUrl.isBlank()) return;
        var resposta = sqsClient.receiveMessage(ReceiveMessageRequest.builder().queueUrl(queueUrl)
                .maxNumberOfMessages(10).waitTimeSeconds(5).build());
        for (var mensagem : resposta.messages()) {
            try {
                if (comandos.processar(mensagem.body())) {
                    sqsClient.deleteMessage(DeleteMessageRequest.builder().queueUrl(queueUrl)
                            .receiptHandle(mensagem.receiptHandle()).build());
                }
            } catch (Exception exception) {
                log.error("Falha ao processar comando SQS; mensagem mantida para retry/DLQ", exception);
            }
        }
    }
}
