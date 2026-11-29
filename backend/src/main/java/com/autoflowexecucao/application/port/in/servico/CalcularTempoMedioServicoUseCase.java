package com.autoflowexecucao.application.port.in.servico;

import com.autoflowexecucao.application.output.servico.TempoMedioServicoMetricaOutput;

import java.util.List;

public interface CalcularTempoMedioServicoUseCase {
    List<TempoMedioServicoMetricaOutput> execute();
}
