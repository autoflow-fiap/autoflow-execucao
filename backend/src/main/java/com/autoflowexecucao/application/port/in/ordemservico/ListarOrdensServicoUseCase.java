package com.autoflowexecucao.application.port.in.ordemservico;

import com.autoflowexecucao.application.input.PageQuery;
import com.autoflowexecucao.application.input.ordemservico.OrdemServicoFiltroInput;
import com.autoflowexecucao.application.output.PageResult;
import com.autoflowexecucao.domain.ordemservico.OrdemServico;

public interface ListarOrdensServicoUseCase {
    PageResult<OrdemServico> execute(
            OrdemServicoFiltroInput filtro,
            PageQuery pageQuery,
            String emailUsuarioLogado);
}
