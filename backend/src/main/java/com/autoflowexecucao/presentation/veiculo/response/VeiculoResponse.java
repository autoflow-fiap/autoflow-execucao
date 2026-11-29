package com.autoflowexecucao.presentation.veiculo.response;

import com.autoflowexecucao.presentation.cliente.response.ClienteVeiculoResponse;

public record VeiculoResponse(
        Long id,
        String marca,
        int ano,
        String placa,
        String modelo,
        ClienteVeiculoResponse cliente
) {


}

