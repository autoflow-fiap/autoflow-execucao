package com.autoflowexecucao.application.output.pecainsumo;

import com.autoflowexecucao.domain.pecainsumo.CategoriaPecaInsumo;

import java.math.BigDecimal;

public record EstoqueItemOutput(
        Long id,
        String nome,
        CategoriaPecaInsumo tipo,
        BigDecimal valor,
        int quantidade
) {
}
