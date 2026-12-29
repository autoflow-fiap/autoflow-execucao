package com.autoflowexecucao.infrastructure.messaging;

import com.autoflowexecucao.application.service.ExecucaoComandoService;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.DeleteMessageRequest;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageRequest;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageResponse;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ExecucaoCommandConsumerTest {
    private final SqsClient sqs = mock(SqsClient.class);
    private final ExecucaoComandoService comandos = mock(ExecucaoComandoService.class);

    @Test
    void naoConsultaFilaQuandoConsumerEstaDesabilitado() {
        consumer(false, "queue-url").consumir();

        verifyNoInteractions(sqs, comandos);
    }

    @Test
    void naoConsultaFilaSemUrlConfigurada() {
        consumer(true, " ").consumir();

        verifyNoInteractions(sqs, comandos);
    }

    @Test
    void recebeMensagensEApagaSomenteAsProcessadas() {
        when(sqs.receiveMessage(any(ReceiveMessageRequest.class))).thenReturn(ReceiveMessageResponse.builder()
                .messages(message("processed", "receipt-1"), message("deferred", "receipt-2")).build());
        when(comandos.processar("processed")).thenReturn(true);
        when(comandos.processar("deferred")).thenReturn(false);

        consumer(true, "queue-url").consumir();

        verify(sqs).deleteMessage(DeleteMessageRequest.builder().queueUrl("queue-url")
                .receiptHandle("receipt-1").build());
        verify(sqs, times(1)).deleteMessage(any(DeleteMessageRequest.class));
        verify(comandos).processar("processed");
        verify(comandos).processar("deferred");
    }

    @Test
    void respostaVaziaNaoExecutaComando() {
        when(sqs.receiveMessage(any(ReceiveMessageRequest.class)))
                .thenReturn(ReceiveMessageResponse.builder().build());

        assertDoesNotThrow(() -> consumer(true, "queue-url").consumir());

        verify(sqs).receiveMessage(any(ReceiveMessageRequest.class));
        verifyNoInteractions(comandos);
        verify(sqs, never()).deleteMessage(any(DeleteMessageRequest.class));
    }

    @Test
    void falhaDeProcessamentoMantemMensagemNaFilaParaRetry() {
        when(sqs.receiveMessage(any(ReceiveMessageRequest.class))).thenReturn(ReceiveMessageResponse.builder()
                .messages(message("invalid", "receipt-1")).build());
        when(comandos.processar("invalid")).thenThrow(new ExecucaoComandoService.MensagemInvalidaException(
                "envelope invalido"));

        assertDoesNotThrow(() -> consumer(true, "queue-url").consumir());

        verify(sqs, never()).deleteMessage(any(DeleteMessageRequest.class));
    }

    private ExecucaoCommandConsumer consumer(boolean enabled, String queueUrl) {
        return new ExecucaoCommandConsumer(sqs, comandos, enabled, queueUrl);
    }

    private static Message message(String body, String receiptHandle) {
        return Message.builder().body(body).receiptHandle(receiptHandle).build();
    }
}
