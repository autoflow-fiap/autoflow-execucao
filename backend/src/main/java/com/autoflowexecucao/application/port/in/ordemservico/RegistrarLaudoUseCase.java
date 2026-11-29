package com.autoflowexecucao.application.port.in.ordemservico;

import com.autoflowexecucao.domain.ordemservico.OrdemServico;

public interface RegistrarLaudoUseCase {
    OrdemServico execute(String numeroOs, String emailUsuarioLogado, String laudo);
}
