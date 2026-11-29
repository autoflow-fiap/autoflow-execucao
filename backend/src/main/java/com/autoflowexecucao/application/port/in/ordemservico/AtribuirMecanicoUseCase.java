package com.autoflowexecucao.application.port.in.ordemservico;

import com.autoflowexecucao.domain.ordemservico.OrdemServico;

public interface AtribuirMecanicoUseCase {
    OrdemServico execute(String numeroOs, Long mecanicoId, String mecanicoEmail);
}
