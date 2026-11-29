package com.autoflowexecucao.presentation.cliente.response;

import com.autoflowexecucao.domain.cliente.ClienteStatus;
import com.autoflowexecucao.presentation.veiculo.response.VeiculoClienteResponse;

import java.util.List;

public record ClienteResponse(
        Long id,
        String nome,
        String cpfCnpj,
        String telefone,
        String email,
        ClienteStatus status,
        List<VeiculoClienteResponse> veiculos) {
}
