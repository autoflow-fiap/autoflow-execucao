package com.autoflowexecucao.application.port.in.orcamento;

import com.autoflowexecucao.application.input.orcamento.OrcamentoFiltro;
import com.autoflowexecucao.domain.orcamento.Orcamento;

import java.util.List;

public interface ConsultarOrcamentosUseCase {
    List<Orcamento> execute(String emailUsuario, OrcamentoFiltro filtro);
}
