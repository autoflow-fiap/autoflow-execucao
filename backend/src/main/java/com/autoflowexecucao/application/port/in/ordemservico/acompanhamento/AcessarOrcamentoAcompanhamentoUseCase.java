package com.autoflowexecucao.application.port.in.ordemservico.acompanhamento;

import com.autoflowexecucao.domain.orcamento.Orcamento;

public interface AcessarOrcamentoAcompanhamentoUseCase {
    Orcamento consultar(Long orcamentoId, String token);
    Orcamento aprovar(Long orcamentoId, String token);
}
