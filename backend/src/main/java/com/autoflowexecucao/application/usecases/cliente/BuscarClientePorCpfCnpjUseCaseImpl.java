package com.autoflowexecucao.application.usecases.cliente;

import com.autoflowexecucao.application.exception.ClienteNaoEncontradoException;
import com.autoflowexecucao.application.gateway.ClienteGateway;
import com.autoflowexecucao.application.output.cliente.ClienteOutput;
import com.autoflowexecucao.application.port.in.cliente.BuscarClientePorCpfCnpjUseCase;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class BuscarClientePorCpfCnpjUseCaseImpl implements BuscarClientePorCpfCnpjUseCase {

    private final ClienteGateway clienteGateway;

    @Override
    public ClienteOutput execute(String cpfCnpj) {
        return clienteGateway.findByCpfCnpj(cpfCnpj)
                .orElseThrow(() -> new ClienteNaoEncontradoException(
                        "Cliente não encontrado com o CPF/CNPJ: " + cpfCnpj));
    }
}
