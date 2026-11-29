package com.autoflowexecucao.application.port.in.ordemservico.acompanhamento;

import com.autoflowexecucao.application.output.ordemservico.acompanhamento.AcompanhamentoPublicoOutput;

public interface ConsultarAcompanhamentoPublicoUseCase {
    AcompanhamentoPublicoOutput execute(String token);
}
