package com.autoflowexecucao.application.port.in.servico;

import com.autoflowexecucao.application.input.servico.ServicoInput;
import com.autoflowexecucao.application.output.servico.ServicoOutput;

public interface AtualizarServicoUseCase {
    ServicoOutput execute(Long id, ServicoInput input);
}
