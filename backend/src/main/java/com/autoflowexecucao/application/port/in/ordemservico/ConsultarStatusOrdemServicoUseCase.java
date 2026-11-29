package com.autoflowexecucao.application.port.in.ordemservico;

import com.autoflowexecucao.application.output.ordemservico.StatusOrdemServicoOutput;

public interface ConsultarStatusOrdemServicoUseCase {
    StatusOrdemServicoOutput execute(String numeroOs, String emailUsuarioAutenticado);
}
