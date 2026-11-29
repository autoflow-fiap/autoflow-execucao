package com.autoflowexecucao.application.port.in.orcamento;

import com.autoflowexecucao.domain.orcamento.Orcamento;

public interface AprovarOrcamentoUseCase {
    Orcamento execute(Orcamento orcamento, String assinaturaNome);
}
