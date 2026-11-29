package com.autoflowexecucao.application.output.ordemservico;

import com.autoflowexecucao.domain.ordemservico.OrdemServico;

public record OrdemServicoCriadaOutput(OrdemServico ordemServico, String tokenAcompanhamento) {
}
