package com.autoflowexecucao.application.output.ordemservico;

import com.autoflowexecucao.domain.ordemservico.OrdemServico;

public record FinalizarDiagnosticoOutput(OrdemServico ordemServico, Long orcamentoId, String publicUrl) {
}
