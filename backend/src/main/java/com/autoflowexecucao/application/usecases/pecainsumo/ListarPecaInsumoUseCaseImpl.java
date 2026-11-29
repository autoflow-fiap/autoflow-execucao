package com.autoflowexecucao.application.usecases.pecainsumo;

import com.autoflowexecucao.application.gateway.PecaInsumoGateway;
import com.autoflowexecucao.application.output.pecainsumo.PecaInsumoOutput;
import com.autoflowexecucao.application.port.in.pecainsumo.ListarPecaInsumoUseCase;
import lombok.RequiredArgsConstructor;

import java.util.List;


@RequiredArgsConstructor
public class ListarPecaInsumoUseCaseImpl implements ListarPecaInsumoUseCase {

    private final PecaInsumoGateway pecaInsumoGateway;

    @Override
    public List<PecaInsumoOutput> execute() {
        return pecaInsumoGateway.findAll();
    }
}
