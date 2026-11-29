package com.autoflowexecucao.application.output.ordemservico;

import com.autoflowexecucao.domain.ordemservico.StatusOrdemServico;

import java.time.LocalDateTime;

public record StatusOrdemServicoOutput(
        String numeroOs,
        StatusOrdemServico status,
        LocalDateTime ultimaAtualizacao
) {
}
