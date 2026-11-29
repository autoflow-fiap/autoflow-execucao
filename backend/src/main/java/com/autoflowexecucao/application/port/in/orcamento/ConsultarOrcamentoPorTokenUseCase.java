package com.autoflowexecucao.application.port.in.orcamento;

import com.autoflowexecucao.domain.orcamento.Orcamento;

public interface ConsultarOrcamentoPorTokenUseCase {
    Orcamento execute(Long id, String token);
}
