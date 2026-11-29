package com.autoflowexecucao.application.port.in.cliente;

import com.autoflowexecucao.application.output.cliente.ClienteOutput;

public interface ListarClienteUseCase {
    ClienteOutput execute(Long documento);
}
