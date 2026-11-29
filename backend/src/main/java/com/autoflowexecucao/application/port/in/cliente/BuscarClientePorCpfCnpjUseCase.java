package com.autoflowexecucao.application.port.in.cliente;

import com.autoflowexecucao.application.output.cliente.ClienteOutput;

public interface BuscarClientePorCpfCnpjUseCase {
    ClienteOutput execute(String cpfCnpj);
}
