package com.autoflowexecucao.application.port.in.pecainsumo;

import com.autoflowexecucao.application.input.pecainsumo.PecaInsumoInput;
import com.autoflowexecucao.application.output.pecainsumo.PecaInsumoOutput;

public interface AtualizarPecaInsumoUseCase {
    PecaInsumoOutput execute(Long id, PecaInsumoInput request);
}
