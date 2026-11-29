package com.autoflowexecucao.presentation.ordemservico.request;

public record IncluirMecanicoRequest(
        Long mecanicoId,
        String mecanicoEmail
) {
}
