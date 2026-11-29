package com.autoflowexecucao.presentation.cliente.request;

import com.autoflowexecucao.domain.cliente.ClienteStatus;
import jakarta.validation.constraints.NotNull;

public record ClienteStatusRequest(
        @NotNull(message = "O status é obrigatório") ClienteStatus status
) {
}
