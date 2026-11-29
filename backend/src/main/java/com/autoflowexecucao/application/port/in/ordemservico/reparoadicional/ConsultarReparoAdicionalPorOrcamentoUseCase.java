package com.autoflowexecucao.application.port.in.ordemservico.reparoadicional;

import com.autoflowexecucao.domain.ordemservico.reparoadicional.ReparoAdicional;

import java.util.Optional;

public interface ConsultarReparoAdicionalPorOrcamentoUseCase {
    Optional<ReparoAdicional> execute(Long orcamentoId);
}
