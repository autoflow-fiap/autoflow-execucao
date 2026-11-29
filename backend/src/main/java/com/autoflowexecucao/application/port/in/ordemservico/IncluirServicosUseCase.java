package com.autoflowexecucao.application.port.in.ordemservico;

import com.autoflowexecucao.domain.ordemservico.OrdemServico;
import com.autoflowexecucao.domain.ordemservico.ServicoSolicitado;

import java.util.List;

public interface IncluirServicosUseCase {
    OrdemServico execute(String numeroOs, List<ServicoSolicitado> servicos, String emailUsuarioLogado);
}
