package com.autoflowexecucao.application.input.cliente;

import com.autoflowexecucao.domain.cliente.ClienteStatus;

public record ClienteStatusInput(ClienteStatus status) {

    public ClienteStatusInput {
        if (status == null) {
            throw new IllegalArgumentException("O status do cliente é obrigatório.");
        }
    }
}
