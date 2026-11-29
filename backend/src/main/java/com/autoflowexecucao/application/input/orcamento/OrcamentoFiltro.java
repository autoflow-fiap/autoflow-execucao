package com.autoflowexecucao.application.input.orcamento;

import com.autoflowexecucao.domain.orcamento.StatusOrcamento;
import com.autoflowexecucao.domain.orcamento.TipoOrcamento;

public record OrcamentoFiltro(
        StatusOrcamento status,
        String numeroOs,
        String placa,
        String clienteEmail,
        String clienteDocumento,
        TipoOrcamento tipo
) {
}
