package com.autoflowexecucao.application.port.in.ordemservico;

import com.autoflowexecucao.domain.ordemservico.OrdemServico;

public interface FinalizarServicoUseCase {
    OrdemServico execute(String numeroOs, Long servicoId);
}
