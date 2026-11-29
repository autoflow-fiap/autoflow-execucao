package com.autoflowexecucao.presentation.ordemservico.acompanhamento.response;

import com.autoflowexecucao.domain.ordemservico.HistoricoStatusOs;
import com.autoflowexecucao.domain.ordemservico.StatusOrdemServico;

import java.time.LocalDateTime;

public record HistoricoStatusOsResponse(
        StatusOrdemServico status,
        String mensagemCliente,
        LocalDateTime registradoEm
) {
    public static HistoricoStatusOsResponse from(HistoricoStatusOs historico) {
        return new HistoricoStatusOsResponse(
                historico.getStatus(),
                historico.getMensagemCliente(),
                historico.getRegistradoEm()
        );
    }
}
