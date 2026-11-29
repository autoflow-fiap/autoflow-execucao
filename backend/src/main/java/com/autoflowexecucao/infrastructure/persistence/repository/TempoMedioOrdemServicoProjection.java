package com.autoflowexecucao.infrastructure.persistence.repository;

public interface TempoMedioOrdemServicoProjection {
    Long getQuantidadeOrdensFinalizadas();

    Double getTempoMedioSegundos();
}
