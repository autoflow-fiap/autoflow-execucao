package com.autoflowexecucao.application.output.ordemservico.acompanhamento;

import com.autoflowexecucao.domain.ordemservico.HistoricoStatusOs;
import com.autoflowexecucao.domain.ordemservico.StatusOrdemServico;

import java.time.LocalDateTime;

public record HistoricoStatusOsOutput(
        StatusOrdemServico status,
        String mensagemCliente,
        LocalDateTime registradoEm
) {
    public static HistoricoStatusOsOutput from(HistoricoStatusOs historico) {
        return new HistoricoStatusOsOutput(
                historico.getStatus(), historico.getMensagemCliente(), historico.getRegistradoEm());
    }
}
