package com.autoflowexecucao.application.usecases.cliente;

import com.autoflowexecucao.application.gateway.ClienteGateway;
import com.autoflowexecucao.application.output.cliente.ClienteOutput;
import com.autoflowexecucao.application.port.in.cliente.ListarTodosClientesUseCase;
import lombok.RequiredArgsConstructor;

import java.util.List;


@RequiredArgsConstructor
public class ListarTodosClientesUseCaseImpl implements ListarTodosClientesUseCase {

    private final ClienteGateway clienteGateway;

    @Override
    public List<ClienteOutput> execute() {
        return clienteGateway.findAll();
    }
}
