package com.autoflowexecucao.application.port.in.servico;

import com.autoflowexecucao.application.input.servico.ServicoInput;
import com.autoflowexecucao.application.output.servico.ServicoOutput;

public interface CriarServicoUseCase {
    ServicoOutput execute(ServicoInput input);
}
