package com.autoflowexecucao.application.gateway;

import com.autoflowexecucao.domain.orcamento.TipoOrcamento;

public interface OrcamentoVersioningGateway {

    int proximaVersao(Long ordemServicoId, TipoOrcamento tipo);

    int proximaVersaoPorNumeroOs(String numeroOs, TipoOrcamento tipo);

    void substituirDisponivelAtual(Long ordemServicoId, TipoOrcamento tipo);
}
