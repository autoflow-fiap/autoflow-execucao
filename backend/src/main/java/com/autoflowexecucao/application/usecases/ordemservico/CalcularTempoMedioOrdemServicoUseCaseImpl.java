package com.autoflowexecucao.application.usecases.ordemservico;

import com.autoflowexecucao.application.gateway.MetricsGateway;
import com.autoflowexecucao.application.output.ordemservico.TempoMedioOrdemServicoOutput;
import com.autoflowexecucao.application.port.in.ordemservico.CalcularTempoMedioOrdemServicoUseCase;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CalcularTempoMedioOrdemServicoUseCaseImpl implements CalcularTempoMedioOrdemServicoUseCase {

    private final MetricsGateway metricsGateway;

    @Override
    public TempoMedioOrdemServicoOutput execute() {
        MetricsGateway.TempoMedioOrdemServicoData metrica =
                metricsGateway.calcularTempoMedioOrdensServico();
        Double segundos = metrica.tempoMedioSegundos();

        return new TempoMedioOrdemServicoOutput(
                metrica.quantidadeOrdensFinalizadas(),
                segundos,
                segundos == null ? null : segundos / 60,
                segundos == null ? null : segundos / 3600
        );
    }
}
