package com.autoflowexecucao.application.usecases.cliente;

import com.autoflowexecucao.application.exception.ClienteDuplicadoException;
import com.autoflowexecucao.application.exception.ClienteNaoEncontradoException;
import com.autoflowexecucao.application.gateway.ClienteGateway;
import com.autoflowexecucao.application.input.cliente.ClienteInput;
import com.autoflowexecucao.application.output.cliente.ClienteOutput;
import com.autoflowexecucao.application.port.in.cliente.AtualizarClienteUseCase;
import com.autoflowexecucao.domain.cliente.Cliente;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class AtualizarClienteUseCaseImpl implements AtualizarClienteUseCase {

    private final ClienteGateway clienteGateway;

    @Override
    public ClienteOutput execute(Long id, ClienteInput input) {
        var atual = clienteGateway.findById(id)
                .orElseThrow(() -> new ClienteNaoEncontradoException(
                        "Cliente não encontrado com o ID: " + id));

        Cliente.reconstituir(
                atual.id(),
                atual.nome(),
                atual.cpfCnpj(),
                atual.telefone(),
                atual.email(),
                atual.status()
        ).atualizar(input.nome(), input.cpfCnpj(), input.telefone(), input.email());

        if (clienteGateway.existsByCpfCnpjAndIdNot(input.cpfCnpj(), id)) {
            throw new ClienteDuplicadoException("CPF/CNPJ já cadastrado");
        }

        return clienteGateway.update(id, input);
    }
}
