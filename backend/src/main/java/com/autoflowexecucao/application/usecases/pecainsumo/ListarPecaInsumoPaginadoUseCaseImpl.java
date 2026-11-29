package com.autoflowexecucao.application.usecases.pecainsumo;

import com.autoflowexecucao.application.gateway.PecaInsumoGateway;
import com.autoflowexecucao.application.input.PageQuery;
import com.autoflowexecucao.application.input.pecainsumo.PecaInsumoFiltro;
import com.autoflowexecucao.application.output.PageResult;
import com.autoflowexecucao.application.output.pecainsumo.PecaInsumoOutput;
import com.autoflowexecucao.application.port.in.pecainsumo.ListarPecaInsumoPaginadoUseCase;
import com.autoflowexecucao.domain.pecainsumo.CategoriaPecaInsumo;
import lombok.RequiredArgsConstructor;


@RequiredArgsConstructor
public class ListarPecaInsumoPaginadoUseCaseImpl implements ListarPecaInsumoPaginadoUseCase {

    private final PecaInsumoGateway pecaInsumoGateway;

    @Override
    public PageResult<PecaInsumoOutput> execute(
            PageQuery pageQuery,
            String nome,
            CategoriaPecaInsumo tipo) {
        return pecaInsumoGateway.findAll(new PecaInsumoFiltro(nome, tipo), pageQuery);
    }
}
