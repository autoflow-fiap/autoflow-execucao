package com.autoflowexecucao.application.input.ordemservico;

import com.autoflowexecucao.application.input.veiculo.VeiculoInput;

import java.util.List;

public record CriarOrdemServicoCommand(
        String cpfCnpj,
        VeiculoInput veiculo,
        List<Long> servicoIds) {
}
