package com.autoflowexecucao.application.gateway;

import com.autoflowexecucao.application.output.orcamento.OrcamentoPublicacao;
import com.autoflowexecucao.domain.orcamento.Orcamento;

public interface OrcamentoPublicacaoGateway {

    String publicar(Long orcamentoId);

    default OrcamentoPublicacao publicarComLinks(Long orcamentoId) {
        return new OrcamentoPublicacao(publicar(orcamentoId), null);
    }

    boolean validarToken(Orcamento orcamento, String token);
}
