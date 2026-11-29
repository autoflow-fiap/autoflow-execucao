package com.autoflowexecucao.application.port.in.servico;

import com.autoflowexecucao.application.input.servico.PageInput;
import com.autoflowexecucao.application.output.servico.PageOutput;
import com.autoflowexecucao.application.output.servico.ServicoOutput;

public interface ListarServicosUseCase {
    PageOutput<ServicoOutput> execute(PageInput page);
}
