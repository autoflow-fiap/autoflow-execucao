package com.autoflowexecucao.application.port.in.ordemservico;

import com.autoflowexecucao.application.output.ordemservico.OrdemServicoDetalheOutput;

public interface DetalharOrdemServicoUseCase {
    OrdemServicoDetalheOutput execute(String numeroOs);
}
