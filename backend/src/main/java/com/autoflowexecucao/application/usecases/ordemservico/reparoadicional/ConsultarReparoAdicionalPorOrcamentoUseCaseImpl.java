package com.autoflowexecucao.application.usecases.ordemservico.reparoadicional;

import com.autoflowexecucao.application.gateway.ReparoAdicionalGateway;
import com.autoflowexecucao.application.port.in.ordemservico.reparoadicional.ConsultarReparoAdicionalPorOrcamentoUseCase;
import com.autoflowexecucao.domain.ordemservico.reparoadicional.ReparoAdicional;
import lombok.RequiredArgsConstructor;

import java.util.Optional;


@RequiredArgsConstructor
public class ConsultarReparoAdicionalPorOrcamentoUseCaseImpl implements ConsultarReparoAdicionalPorOrcamentoUseCase {

    private final ReparoAdicionalGateway reparoAdicionalGateway;

    @Override
    public Optional<ReparoAdicional> execute(Long orcamentoId) {
        return reparoAdicionalGateway.findByOrcamentoId(orcamentoId);
    }
}
