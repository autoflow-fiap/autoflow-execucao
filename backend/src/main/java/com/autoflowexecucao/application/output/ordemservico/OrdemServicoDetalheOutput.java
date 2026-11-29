package com.autoflowexecucao.application.output.ordemservico;

import com.autoflowexecucao.domain.orcamento.Orcamento;
import com.autoflowexecucao.domain.ordemservico.OrdemServico;

public record OrdemServicoDetalheOutput(
        OrdemServico ordemServico,
        Orcamento orcamentoAtual
) {
}
