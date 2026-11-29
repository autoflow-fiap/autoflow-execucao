package com.autoflowexecucao.application.usecases.veiculo;

import com.autoflowexecucao.application.exception.VeiculoNaoEncontradoException;
import com.autoflowexecucao.application.gateway.VeiculoGateway;
import com.autoflowexecucao.application.output.veiculo.VeiculoOutput;
import com.autoflowexecucao.application.port.in.veiculo.BuscarVeiculoUseCase;
import com.autoflowexecucao.application.security.AuthorizationService;
import lombok.RequiredArgsConstructor;


@RequiredArgsConstructor
public class BuscarVeiculoUseCaseImpl implements BuscarVeiculoUseCase {

    private final VeiculoGateway veiculoGateway;
    private final AuthorizationService authorizationService;

    @Override
    public VeiculoOutput execute(Long id) {
        VeiculoOutput veiculo = veiculoGateway.findById(id)
                .orElseThrow(() -> new VeiculoNaoEncontradoException(
                        "Veículo não encontrado com o ID: " + id));

        authorizationService.validarPermissao(veiculo);
        return veiculo;
    }
}
