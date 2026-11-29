package com.autoflowexecucao.application.port.in.ordemservico.acompanhamento;

import com.autoflowexecucao.domain.ordemservico.OrdemServico;

public interface EnviarLinkAcompanhamentoUseCase {
    void execute(OrdemServico ordemServico, String token);
}
