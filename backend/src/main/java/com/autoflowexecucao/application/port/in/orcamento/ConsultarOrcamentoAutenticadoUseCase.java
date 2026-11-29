package com.autoflowexecucao.application.port.in.orcamento;

import com.autoflowexecucao.domain.orcamento.Orcamento;

public interface ConsultarOrcamentoAutenticadoUseCase {
    Orcamento execute(Long id, String email);
}
