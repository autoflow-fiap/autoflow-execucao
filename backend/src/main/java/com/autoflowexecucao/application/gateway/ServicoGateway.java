package com.autoflowexecucao.application.gateway;

import com.autoflowexecucao.application.input.servico.PageInput;
import com.autoflowexecucao.application.output.servico.PageOutput;
import com.autoflowexecucao.domain.servico.Servico;

import java.util.Optional;

public interface ServicoGateway {

    Servico save(Servico servico);

    Servico update(Servico servico);

    Optional<Servico> findById(Long id);

    boolean existsByNomeIgnoreCase(String nome);

    PageOutput<Servico> findAllByAtivoTrue(PageInput page);

    void inativar(Long id);

}
