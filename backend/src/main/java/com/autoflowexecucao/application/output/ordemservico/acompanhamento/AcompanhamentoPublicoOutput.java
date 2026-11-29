package com.autoflowexecucao.application.output.ordemservico.acompanhamento;

import com.autoflowexecucao.domain.ordemservico.StatusOrdemServico;

import java.time.LocalDateTime;

public record AcompanhamentoPublicoOutput(
        String numeroOs,
        StatusOrdemServico status,
        LocalDateTime dataAbertura,
        LocalDateTime execucaoIniciadaEm,
        LocalDateTime finalizadaEm,
        LocalDateTime entregueEm,
        Long orcamentoId
) {
}
