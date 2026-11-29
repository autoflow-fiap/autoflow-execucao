package com.autoflowexecucao.application.input.ordemservico.reparoadicional;

public record ItemReparoAdicionalCommand(
        Long pecaInsumoId,
        Integer quantidade
) {
}
