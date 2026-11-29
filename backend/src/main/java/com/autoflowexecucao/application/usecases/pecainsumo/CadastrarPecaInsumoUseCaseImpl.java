package com.autoflowexecucao.application.usecases.pecainsumo;

import com.autoflowexecucao.application.exception.ApplicationException;
import com.autoflowexecucao.application.gateway.PecaInsumoGateway;
import com.autoflowexecucao.application.input.pecainsumo.PecaInsumoInput;
import com.autoflowexecucao.application.output.pecainsumo.PecaInsumoOutput;
import com.autoflowexecucao.application.port.in.pecainsumo.CadastrarPecaInsumoUseCase;
import lombok.RequiredArgsConstructor;


@RequiredArgsConstructor
public class CadastrarPecaInsumoUseCaseImpl implements CadastrarPecaInsumoUseCase {

    private final PecaInsumoGateway pecaInsumoGateway;

    @Override
    public PecaInsumoOutput execute(PecaInsumoInput request) {

        if (pecaInsumoGateway.findByNomeIgnoreCase(request.nome()).isPresent()) {
            throw ApplicationException.badRequest("Peça/Insumo já foi cadastrado");
        }
        return pecaInsumoGateway.save(request);
    }
}
