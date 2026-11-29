package com.autoflowexecucao.application.port.in.cliente;

import com.autoflowexecucao.application.input.cliente.ClienteInput;
import com.autoflowexecucao.application.output.cliente.ClienteOutput;

public interface CriarClienteUseCase {
    ClienteOutput execute(ClienteInput input);
}
