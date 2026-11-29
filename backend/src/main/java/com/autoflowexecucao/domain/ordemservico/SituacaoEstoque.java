package com.autoflowexecucao.domain.ordemservico;

public record SituacaoEstoque(
        Integer quantidadeDisponivel,
        MotivoPendenciaItem motivoPendencia
) {
}