package com.autoflowexecucao.application.output.ordemservico.acompanhamento;

import com.autoflowexecucao.domain.ordemservico.ItemNecessario;
import com.autoflowexecucao.domain.ordemservico.MotivoPendenciaItem;
import com.autoflowexecucao.domain.ordemservico.StatusItemNecessario;
import com.autoflowexecucao.domain.pecainsumo.CategoriaPecaInsumo;

import java.math.BigDecimal;

public record ItemNecessarioOutput(
        Long pecaInsumoId,
        String nome,
        CategoriaPecaInsumo tipo,
        BigDecimal valorUnitario,
        Integer quantidade,
        BigDecimal valorTotal,
        StatusItemNecessario status,
        MotivoPendenciaItem motivoPendencia,
        Integer quantidadeDisponivel,
        String mensagemStatus
) {
    public static ItemNecessarioOutput from(ItemNecessario item) {
        return new ItemNecessarioOutput(
                item.getPecaInsumoId(), item.getNome(), item.getTipo(), item.getValorUnitario(),
                item.getQuantidade(), item.getValorTotal(), item.getStatus(), item.getMotivoPendencia(),
                item.getQuantidadeDisponivel(), item.getMensagemStatus());
    }
}
