package com.autoflowexecucao.application.port.in.orcamento;

import com.autoflowexecucao.domain.orcamento.Orcamento;

public interface ConsultarOrcamentoDaOsUseCase {
    Orcamento execute(Long id, String numeroOs);
}
