package com.autoflowexecucao.application.port.in.cliente;

import com.autoflowexecucao.application.output.cliente.ClienteOutput;

import java.util.List;

public interface ListarTodosClientesUseCase {
    List<ClienteOutput> execute();
}
