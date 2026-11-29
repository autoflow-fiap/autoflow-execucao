package com.autoflowexecucao.application.port.in.pecainsumo;

import com.autoflowexecucao.application.input.PageQuery;
import com.autoflowexecucao.application.output.PageResult;
import com.autoflowexecucao.application.output.pecainsumo.PecaInsumoOutput;
import com.autoflowexecucao.domain.pecainsumo.CategoriaPecaInsumo;

public interface ListarPecaInsumoPaginadoUseCase {
    PageResult<PecaInsumoOutput> execute(PageQuery pageQuery, String nome, CategoriaPecaInsumo tipo);
}
