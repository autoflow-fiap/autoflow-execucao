package com.autoflowexecucao.presentation.ordemservico.acompanhamento.response;

import com.autoflowexecucao.domain.ordemservico.StatusServicoOs;

import java.math.BigDecimal;

public record ServicoAcompanhamentoResponse(
        Long id,
        String nome,
        BigDecimal valor,
        StatusServicoOs status
) {
}