package com.autoflowexecucao.application.input.pecainsumo;

import com.autoflowexecucao.domain.pecainsumo.CategoriaPecaInsumo;

import java.math.BigDecimal;

public record PecaInsumoInput(
        String nome,
        BigDecimal valor,
        int quantidade,
        CategoriaPecaInsumo tipo
) {
}
