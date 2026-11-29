package com.autoflowexecucao.application.usecases.pecainsumo;

import com.autoflowexecucao.application.exception.ApplicationException;
import com.autoflowexecucao.application.gateway.PecaInsumoGateway;
import com.autoflowexecucao.application.input.pecainsumo.PecaInsumoInput;
import com.autoflowexecucao.application.output.pecainsumo.PecaInsumoOutput;
import com.autoflowexecucao.application.port.in.pecainsumo.AtualizarPecaInsumoUseCase;
import lombok.RequiredArgsConstructor;


@RequiredArgsConstructor
public class AtualizarPecaInsumoUseCaseImpl implements AtualizarPecaInsumoUseCase {

    private final PecaInsumoGateway pecaInsumoGateway;

    @Override
    public PecaInsumoOutput execute(
            Long id,
            PecaInsumoInput request) {

        pecaInsumoGateway.findById(id).orElseThrow(() ->
                ApplicationException.notFound(
                        "Peça/Insumo não encontrado com o ID: " + id));
        return pecaInsumoGateway.update(id, request);
    }
}
