package com.autoflowexecucao.application.port.in.pecainsumo;

import com.autoflowexecucao.application.output.pecainsumo.PecaInsumoOutput;

public interface BuscarEAtualizarPecaInsumoPorIdUseCase {
    PecaInsumoOutput execute(Long id);
}
