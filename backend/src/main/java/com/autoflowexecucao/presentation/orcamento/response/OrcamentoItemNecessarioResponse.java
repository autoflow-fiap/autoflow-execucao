package com.autoflowexecucao.presentation.orcamento.response;

import com.autoflowexecucao.domain.orcamento.OrcamentoItemNecessario;
import com.autoflowexecucao.domain.pecainsumo.CategoriaPecaInsumo;

import java.math.BigDecimal;

public record OrcamentoItemNecessarioResponse(
        Long pecaInsumoId,
        Long servicoOsId,
        String nome,
        CategoriaPecaInsumo tipo,
        BigDecimal valorUnitario,
        Integer quantidade,
        BigDecimal valorTotal
) {
    public static OrcamentoItemNecessarioResponse from(OrcamentoItemNecessario item) {
        return new OrcamentoItemNecessarioResponse(
                item.getPecaInsumoId(),
                item.getServicoOsId(),
                item.getNome(),
                item.getTipo(),
                item.getValorUnitario(),
                item.getQuantidade(),
                item.getValorTotal()
        );
    }
}
