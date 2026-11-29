package com.autoflowexecucao.application.usecases.pecainsumo;

import com.autoflowexecucao.application.exception.ApplicationException;
import com.autoflowexecucao.application.gateway.PecaInsumoGateway;
import com.autoflowexecucao.application.port.in.pecainsumo.DeletarPecaInsumoUseCase;
import lombok.RequiredArgsConstructor;


@RequiredArgsConstructor
public class DeletarPecaInsumoUseCaseImpl implements DeletarPecaInsumoUseCase {

    private final PecaInsumoGateway pecaInsumoGateway;

    @Override
    public void execute(Long id) {

        if (!pecaInsumoGateway.existsById(id)) {
            throw ApplicationException.notFound("Peça/Insumo não encontrado com o ID: " + id);
        }

        pecaInsumoGateway.deleteById(id);
    }
}
