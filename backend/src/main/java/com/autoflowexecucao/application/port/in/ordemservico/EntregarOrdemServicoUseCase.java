package com.autoflowexecucao.application.port.in.ordemservico;

import com.autoflowexecucao.domain.ordemservico.OrdemServico;

public interface EntregarOrdemServicoUseCase {
    OrdemServico execute(String numeroOs);
}
