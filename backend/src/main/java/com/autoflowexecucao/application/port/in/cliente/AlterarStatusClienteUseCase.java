package com.autoflowexecucao.application.port.in.cliente;

import com.autoflowexecucao.application.input.cliente.ClienteStatusInput;
import com.autoflowexecucao.application.output.cliente.ClienteOutput;

public interface AlterarStatusClienteUseCase {
    ClienteOutput execute(Long id, ClienteStatusInput input);
}
