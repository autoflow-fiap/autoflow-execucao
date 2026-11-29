package com.autoflowexecucao.application.gateway;

import com.autoflowexecucao.domain.orcamento.Orcamento;
import com.autoflowexecucao.domain.ordemservico.OrdemServico;
import com.autoflowexecucao.domain.ordemservico.reparoadicional.ReparoAdicional;

import java.time.LocalDateTime;

public interface OrcamentoComplementarGateway {

    Orcamento criarESalvar(
            OrdemServico ordemServico,
            ReparoAdicional reparo,
            LocalDateTime criadoEm
    );
}
