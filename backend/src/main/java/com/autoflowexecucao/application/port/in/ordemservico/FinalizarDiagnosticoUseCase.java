package com.autoflowexecucao.application.port.in.ordemservico;

import com.autoflowexecucao.application.output.ordemservico.FinalizarDiagnosticoOutput;

public interface FinalizarDiagnosticoUseCase {
    FinalizarDiagnosticoOutput execute(String numeroOs, String emailUsuarioLogado);
}
