package com.autoflowexecucao.presentation.ordemservico.response;


public record TempoMedioOrdemServicoResponse(
        Long quantidadeOrdensFinalizadas,
        Double tempoMedioSegundos,
        Double tempoMedioMinutos,
        Double tempoMedioHoras
) {
}
