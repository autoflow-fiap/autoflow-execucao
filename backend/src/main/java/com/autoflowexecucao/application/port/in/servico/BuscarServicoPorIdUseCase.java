package com.autoflowexecucao.application.port.in.servico;

import com.autoflowexecucao.application.output.servico.ServicoOutput;

public interface BuscarServicoPorIdUseCase {
    ServicoOutput execute(Long id);
}
