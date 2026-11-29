package com.autoflowexecucao.application.usecases.cliente;

import com.autoflowexecucao.application.exception.ClienteNaoEncontradoException;
import com.autoflowexecucao.application.gateway.ClienteGateway;
import com.autoflowexecucao.application.output.cliente.ClienteOutput;
import com.autoflowexecucao.application.port.in.cliente.BuscarClientePorEmailUseCase;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class BuscarClientePorEmailUseCaseImpl implements BuscarClientePorEmailUseCase {

    private final ClienteGateway clienteGateway;

    @Override
    public ClienteOutput execute(String email) {
        return clienteGateway.findByUsuarioEmail(email)
                .orElseThrow(() -> new ClienteNaoEncontradoException("Cliente não encontrado"));
    }
}
