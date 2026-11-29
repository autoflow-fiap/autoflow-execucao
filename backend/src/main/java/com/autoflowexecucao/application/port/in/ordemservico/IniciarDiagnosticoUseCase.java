package com.autoflowexecucao.application.port.in.ordemservico;

import com.autoflowexecucao.domain.ordemservico.OrdemServico;

public interface IniciarDiagnosticoUseCase {
    OrdemServico execute(String numeroOs, String emailUsuarioLogado);
}
