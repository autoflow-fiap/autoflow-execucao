package com.autoflowexecucao.application.input.ordemservico;

import com.autoflowexecucao.domain.ordemservico.StatusOrdemServico;

public record OrdemServicoFiltroInput(String cliente, String numeroOs, StatusOrdemServico status) {
}
