package com.autoflowexecucao.application.usecases.cliente;

import com.autoflowexecucao.application.exception.ClienteNaoEncontradoException;
import com.autoflowexecucao.application.gateway.ClienteGateway;
import com.autoflowexecucao.application.input.cliente.ClienteStatusInput;
import com.autoflowexecucao.application.output.cliente.ClienteOutput;
import com.autoflowexecucao.application.port.in.cliente.AlterarStatusClienteUseCase;
import com.autoflowexecucao.domain.cliente.Cliente;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class AlterarStatusClienteUseCaseImpl implements AlterarStatusClienteUseCase {

    private final ClienteGateway clienteGateway;

    @Override
    public ClienteOutput execute(Long id, ClienteStatusInput input) {
        ClienteOutput atual = clienteGateway.findById(id)
                .orElseThrow(() -> new ClienteNaoEncontradoException(
                        "Cliente não encontrado com o ID: " + id));

        Cliente.reconstituir(
                atual.id(),
                atual.nome(),
                atual.cpfCnpj(),
                atual.telefone(),
                atual.email(),
                atual.status()
        ).alterarStatus(input.status());

        return clienteGateway.updateStatus(id, input.status());
    }
}
