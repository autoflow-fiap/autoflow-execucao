package com.autoflowexecucao.application.port.in.ordemservico.acompanhamento;

import com.autoflowexecucao.application.output.ordemservico.acompanhamento.TokenAcompanhamentoOutput;

public interface GerarTokenAcompanhamentoUseCase {
    TokenAcompanhamentoOutput execute(Long ordemServicoId);
}
