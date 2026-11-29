package com.autoflowexecucao.application.gateway;

import com.autoflowexecucao.domain.orcamento.Orcamento;

public interface OrcamentoDocumentoGateway {

    byte[] gerarPdf(Orcamento orcamento);
}
