package com.autoflowexecucao.application.gateway;


import com.autoflowexecucao.application.input.PageQuery;
import com.autoflowexecucao.application.input.pecainsumo.PecaInsumoFiltro;
import com.autoflowexecucao.application.input.pecainsumo.PecaInsumoInput;
import com.autoflowexecucao.application.output.PageResult;
import com.autoflowexecucao.application.output.pecainsumo.PecaInsumoOutput;

import java.util.List;
import java.util.Optional;

public interface PecaInsumoGateway {


    Optional<PecaInsumoOutput> findById(Long id);


    Optional<PecaInsumoOutput> findByNomeIgnoreCase(String nome);

    PecaInsumoOutput save(PecaInsumoInput input);

    PecaInsumoOutput update(Long id, PecaInsumoInput input);

    List<PecaInsumoOutput> findAll();

    PageResult<PecaInsumoOutput> findAll(PecaInsumoFiltro filtro, PageQuery pageQuery);

    boolean existsById(Long id);

    void deleteById(Long id);

}
