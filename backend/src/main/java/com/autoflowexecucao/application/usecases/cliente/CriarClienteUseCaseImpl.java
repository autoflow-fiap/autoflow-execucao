package com.autoflowexecucao.application.usecases.cliente;

import com.autoflowexecucao.application.exception.ClienteDuplicadoException;
import com.autoflowexecucao.application.gateway.ClienteGateway;
import com.autoflowexecucao.application.input.cliente.ClienteInput;
import com.autoflowexecucao.application.output.cliente.ClienteOutput;
import com.autoflowexecucao.application.port.in.cliente.CriarClienteUseCase;
import com.autoflowexecucao.domain.cliente.Cliente;
import lombok.RequiredArgsConstructor;


@RequiredArgsConstructor
public class CriarClienteUseCaseImpl implements CriarClienteUseCase {

    private final ClienteGateway clienteGateway;

    @Override
    public ClienteOutput execute(ClienteInput input) {
        Cliente.criar(input.nome(), input.cpfCnpj(), input.telefone(), input.email());
        if (clienteGateway.existsByCpfCnpj(input.cpfCnpj())) {
            throw new ClienteDuplicadoException("CPF/CNPJ já cadastrado");
        }

        return clienteGateway.save(input);
    }
}
