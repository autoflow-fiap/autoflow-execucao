package com.autoflowexecucao.application.usecases.ordemservico.reparoadicional;

import com.autoflowexecucao.application.port.in.ordemservico.reparoadicional.AprovarReparoAdicionalPorOrcamentoUseCase;
import com.autoflowexecucao.application.port.in.ordemservico.reparoadicional.AprovarReparoAdicionalUseCase;
import com.autoflowexecucao.application.port.in.ordemservico.reparoadicional.ConsultarReparoAdicionalPorOrcamentoUseCase;
import com.autoflowexecucao.application.transaction.TransactionalUseCase;
import lombok.RequiredArgsConstructor;


@RequiredArgsConstructor
public class AprovarReparoAdicionalPorOrcamentoUseCaseImpl implements AprovarReparoAdicionalPorOrcamentoUseCase {

    private final ConsultarReparoAdicionalPorOrcamentoUseCase consultarPorOrcamentoUseCase;
    private final AprovarReparoAdicionalUseCase aprovarReparoAdicionalUseCase;

    @TransactionalUseCase
    @Override
    public boolean executeSeExistir(Long orcamentoId) {
        return consultarPorOrcamentoUseCase.execute(orcamentoId)
                .map(reparo -> {
                    aprovarReparoAdicionalUseCase.execute(reparo.getId());
                    return true;
                })
                .orElse(false);
    }

    @TransactionalUseCase
    @Override
    public void executeObrigatorio(Long orcamentoId) {
        var reparo = consultarPorOrcamentoUseCase.execute(orcamentoId)
                .orElseThrow(() -> new IllegalArgumentException("Reparo adicional não encontrado."));
        aprovarReparoAdicionalUseCase.execute(reparo.getId());
    }
}
