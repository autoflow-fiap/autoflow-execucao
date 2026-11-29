package com.autoflowexecucao.application.usecases.ordemservico;

import com.autoflowexecucao.application.gateway.OrcamentoPublicacaoGateway;
import com.autoflowexecucao.application.output.orcamento.OrcamentoPublicacao;
import org.springframework.stereotype.Service;

@Service
public class PublicarOrcamentoDiagnosticoService {

    private final OrcamentoPublicacaoGateway publicacaoGateway;

    public PublicarOrcamentoDiagnosticoService(OrcamentoPublicacaoGateway publicacaoGateway) {
        this.publicacaoGateway = publicacaoGateway;
    }

    public OrcamentoPublicacao publicar(Long orcamentoId) {
        return publicacaoGateway.publicarComLinks(orcamentoId);
    }
}
