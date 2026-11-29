package com.autoflowexecucao.application.port.in.cliente;

import com.autoflowexecucao.application.input.cliente.ClienteInput;
import com.autoflowexecucao.application.output.cliente.ClienteOutput;

public interface AtualizarClienteUseCase {
    ClienteOutput execute(Long id, ClienteInput input);
}
