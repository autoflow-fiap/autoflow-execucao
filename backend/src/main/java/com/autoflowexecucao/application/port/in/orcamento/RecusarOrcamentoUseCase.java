package com.autoflowexecucao.application.port.in.orcamento;

import com.autoflowexecucao.domain.orcamento.Orcamento;

public interface RecusarOrcamentoUseCase {
    Orcamento execute(Orcamento orcamento, String motivo, String assinaturaNome);
}
