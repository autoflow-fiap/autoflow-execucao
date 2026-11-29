package com.autoflowexecucao.application.port.in.ordemservico.acompanhamento;

import com.autoflowexecucao.application.output.ordemservico.acompanhamento.AcompanhamentoOrdemServicoOutput;

import java.util.List;

public interface AcompanharOrdemServicoUseCase {
    List<AcompanhamentoOrdemServicoOutput> execute(String emailCliente);
}
