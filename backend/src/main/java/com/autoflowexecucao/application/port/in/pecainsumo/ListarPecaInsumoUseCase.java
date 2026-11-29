package com.autoflowexecucao.application.port.in.pecainsumo;

import com.autoflowexecucao.application.output.pecainsumo.PecaInsumoOutput;

import java.util.List;

public interface ListarPecaInsumoUseCase {
    List<PecaInsumoOutput> execute();
}
