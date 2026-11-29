package com.autoflowexecucao.application.port.in.pecainsumo;

import com.autoflowexecucao.application.output.pecainsumo.PecaInsumoOutput;

public interface BuscarPecaInsumoPorIdUseCase {
    PecaInsumoOutput execute(Long id);
}
