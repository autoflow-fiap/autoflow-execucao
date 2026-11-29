package com.autoflowexecucao.application.gateway;

import com.autoflowexecucao.application.input.notificacao.MensagemNotificacao;

public interface NotificacaoGateway {
    void enviar(MensagemNotificacao mensagem);
}
