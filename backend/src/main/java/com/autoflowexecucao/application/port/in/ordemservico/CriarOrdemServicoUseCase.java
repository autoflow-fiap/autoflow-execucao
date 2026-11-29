package com.autoflowexecucao.application.port.in.ordemservico;

import com.autoflowexecucao.application.input.ordemservico.CriarOrdemServicoCommand;
import com.autoflowexecucao.application.output.ordemservico.OrdemServicoCriadaOutput;

public interface CriarOrdemServicoUseCase {
    OrdemServicoCriadaOutput execute(CriarOrdemServicoCommand command);
}
